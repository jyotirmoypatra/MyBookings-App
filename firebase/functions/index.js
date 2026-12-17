/**
 * ArtistryBook — scheduled booking reminders.
 *
 * Runs every 30 minutes, scans upcoming bookings across all artists, and sends an FCM
 * push to the owning artist's device for "one day before" and "two hours before" windows,
 * honouring each artist's notification preferences. Cancelled bookings are skipped, and a
 * per-booking flag prevents duplicate reminders.
 *
 * Requires the Blaze plan (scheduled functions + outbound FCM).
 */
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();
const db = getFirestore();

const HALF_HOUR = 30 * 60 * 1000;
const ONE_DAY = 24 * 60 * 60 * 1000;
const TWO_HOURS = 2 * 60 * 60 * 1000;

const REMINDERS = [
  { key: "remindedOneDay", offset: ONE_DAY, pref: "remindOneDayBefore", title: "Appointment tomorrow" },
  { key: "remindedTwoHours", offset: TWO_HOURS, pref: "remindTwoHoursBefore", title: "Appointment in 2 hours" },
];

exports.sendBookingReminders = onSchedule("every 30 minutes", async () => {
  const now = Date.now();

  // Pull bookings in the next ~26 hours (covers both reminder windows), across all artists.
  const windowStart = now - HALF_HOUR;
  const windowEnd = now + ONE_DAY + TWO_HOURS;

  const snap = await db
    .collectionGroup("bookings")
    .where("bookingDate", ">=", startOfDay(windowStart))
    .where("bookingDate", "<=", windowEnd)
    .get();

  const profileCache = {};
  let sent = 0;

  for (const doc of snap.docs) {
    const booking = doc.data();
    if (booking.status === "CANCELLED" || booking.kind === "LEAD") continue;

    const userId = doc.ref.parent.parent.id;
    const eventTime = (booking.bookingDate || 0) + (booking.bookingTimeMinutes || 0) * 60000;

    // Load (and cache) the artist's profile for token + preferences.
    if (!(userId in profileCache)) {
      const userSnap = await db.collection("users").doc(userId).get();
      profileCache[userId] = userSnap.exists ? userSnap.data() : null;
    }
    const profile = profileCache[userId];
    if (!profile || profile.notificationsEnabled === false || !profile.fcmToken) continue;

    for (const r of REMINDERS) {
      if (profile[r.pref] === false) continue;
      if (booking[r.key]) continue; // already reminded

      const triggerAt = eventTime - r.offset;
      // Fire if the trigger time falls within this 30-minute run window.
      if (triggerAt >= now && triggerAt < now + HALF_HOUR) {
        const service = booking.serviceSnapshot
          ? (booking.serviceSnapshot.subcategoryName || booking.serviceSnapshot.categoryName || "Service")
          : "Service";
        try {
          await getMessaging().send({
            token: profile.fcmToken,
            notification: {
              title: r.title,
              body: `${booking.customerName || "Customer"} • ${service}`,
            },
            data: { bookingId: doc.id, type: "REMINDER" },
            android: { priority: "high" },
          });
          await doc.ref.update({ [r.key]: true });
          sent++;
        } catch (e) {
          console.error(`Failed to send reminder for booking ${doc.id}:`, e.message);
        }
      }
    }
  }

  console.log(`Reminder run complete. Sent ${sent} notifications from ${snap.size} candidate bookings.`);
});

function startOfDay(millis) {
  const d = new Date(millis);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}
