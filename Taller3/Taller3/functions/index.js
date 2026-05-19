const { onValueWritten } = require("firebase-functions/v2/database");
const admin = require("firebase-admin");

admin.initializeApp();

exports.notifyAvailableUser = onValueWritten(
  { ref: "usuarios/{uid}/available", region: "us-central1" },
  async (event) => {
    const uid = event.params.uid;
    const before = event.data.before.val();
    const after = event.data.after.val();


    if (before === after || after !== true) return null;


    const userSnap = await admin.database().ref(`usuarios/${uid}`).get();
    const userData = userSnap.val();
    if (!userData) return null;

    const userName = `${userData.nombre} ${userData.apellido}`.trim();


    const usersSnap = await admin.database().ref("usuarios").get();
    const tokens = [];
    usersSnap.forEach((childSnap) => {
      const childUid = childSnap.key;
      const childData = childSnap.val();
      if (childUid !== uid && childData && childData.fcmToken) {
        tokens.push(childData.fcmToken);
      }
    });

    if (tokens.length === 0) {
      console.log("No FCM tokens found for other users.");
      return null;
    }


    const message = {
      notification: {
        title: "Usuario disponible",
        body: `${userName} está disponible ahora`,
      },
      data: {
        uid: uid,
      },
      tokens: tokens,
    };

    const response = await admin.messaging().sendEachForMulticast(message);
    console.log(
      `Notifications sent: ${response.successCount} success, ${response.failureCount} failures`
    );


    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        console.error(`Token[${idx}] failed:`, resp.error);
      }
    });

    return null;
  }
);
