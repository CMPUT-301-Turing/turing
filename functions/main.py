"""Draws lottery winners automatically after registration ends (US 02.05.01)."""
import random
from datetime import datetime, timezone

from firebase_admin import firestore, initialize_app
from firebase_functions import scheduler_fn
from google.cloud.firestore_v1 import FieldFilter

initialize_app()


@scheduler_fn.on_schedule(schedule="every 15 minutes")
def draw_lotteries(event: scheduler_fn.ScheduledEvent) -> None:
    """Draws every lottery whose registration period has ended and isn't drawn yet."""
    db = firestore.client()
    ended = db.collection("lotteries").where(
        filter=FieldFilter("registrationEnd", "<=", datetime.now(timezone.utc))
    )
    for lottery in ended.stream():
        if str(lottery.to_dict().get("status", "")).lower() != "drawn":
            draw(db.transaction(), db, lottery.reference)


@firestore.transactional
def draw(transaction, db, lottery_ref) -> None:
    """Picks winnerCount random entrants as WON, the rest LOST, and notifies them.

    Defer during campsite/owner cleanup and exclude unavailable entrants.
    All eligibility reads precede writes and participate in the transaction,
    so concurrent deletion causes Firestore to retry against the new state.
    """
    lottery = lottery_ref.get(transaction=transaction).to_dict()
    if lottery is None or str(lottery.get("status", "")).lower() == "drawn":
        return
    if lottery.get("removingCampsiteIds"):
        return

    campsite_ids = lottery.get("campsiteID", [])
    if not campsite_ids:
        return
    owners = set(lottery.get("ownerList", []))
    owners.add(lottery.get("ownerId", ""))
    for campsite_id in campsite_ids:
        campsite = db.collection("campsites").document(campsite_id).get(transaction=transaction).to_dict()
        if campsite is None or "deletion" in campsite:
            return
        owners.add(campsite.get("ownerId", ""))

    users = {}

    def active_user(uid):
        if not uid:
            return None
        if uid not in users:
            blocked = db.collection("deletedUsers").document(uid).get(transaction=transaction).exists
            users[uid] = (None if blocked else
                          db.collection("users").document(uid).get(transaction=transaction).to_dict())
        return users[uid]

    if any(active_user(owner) is None for owner in owners):
        return

    entries = [e for e in lottery_ref.collection("entries").stream(transaction=transaction)
               if e.to_dict().get("result") == "PENDING" and active_user(e.id) is not None]
    random.shuffle(entries)
    winner_count = lottery.get("winnerCount", 0)

    name = lottery.get("name") or "the lottery"
    for i, entry in enumerate(entries):
        won = i < winner_count
        transaction.update(entry.reference, {"result": "WON" if won else "LOST"})
        if users[entry.id].get("notificationsEnabled", True) is not False:
            note = db.collection("notifications").document()
            transaction.set(note, {
                "id": note.id,
                "toUserId": entry.id,
                "fromUserId": "",
                "type": "LOTTERY_WON" if won else "LOTTERY_LOST",
                "title": f"You won {name}" if won else f"{name} results",
                "body": "You were picked in the lottery. You can now book your campsite."
                if won else "You were not picked this time.",
                "read": False,
                "createdAt": firestore.SERVER_TIMESTAMP,
            })
    transaction.update(lottery_ref, {"status": "drawn"})
