// Deletes the synced data of H₂Go! (Cloud Firestore, then Firebase Authentication), in the same order as the app.
// Firebase web config is public: access is enforced by firestore.rules (each account only reaches users/{uid}).
// measurementId is left out on purpose: this page must not load Google Analytics.
import { initializeApp } from "https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  reauthenticateWithPopup,
  deleteUser,
  onAuthStateChanged,
  signOut,
} from "https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDocs,
  writeBatch,
} from "https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js";

const firebaseConfig = {
  apiKey: "AIzaSyC3ehgicbiz1hyQgt4MfMk-MqC3-kG0D9k",
  authDomain: "h2go-b5500.firebaseapp.com",
  projectId: "h2go-b5500",
  storageBucket: "h2go-b5500.firebasestorage.app",
  messagingSenderId: "461701577582",
  appId: "1:461701577582:web:7757bb11dcba7516c49f7f",
};

// Firestore accepts at most 500 writes per batch.
const BATCH_LIMIT = 500;

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const provider = new GoogleAuthProvider();

const signInButton = document.getElementById("delete-sign-in");
const confirmButton = document.getElementById("delete-confirm");
const signOutButton = document.getElementById("delete-sign-out");
const emailLine = document.getElementById("delete-account-email");
const statusLine = document.getElementById("delete-status");

let busy = false;

function setStatus(message) {
  statusLine.textContent = message;
}

// Shows the buttons for the current sign-in state. Called after every change, so the page never waits for a refresh.
function render() {
  const user = auth.currentUser;
  signInButton.hidden = Boolean(user);
  emailLine.hidden = !user;
  emailLine.textContent = user ? `Signed in as ${user.email ?? "your Google account"}.` : "";
  confirmButton.hidden = !user;
  signOutButton.hidden = !user;
  for (const button of [signInButton, confirmButton, signOutButton]) {
    button.disabled = busy;
  }
}

function setBusy(value) {
  busy = value;
  render();
}

// Deletes the days and the settings stored under users/{uid}. Returns how many documents were deleted.
async function deleteSyncedData(uid) {
  const userRef = doc(db, "users", uid);
  const dayDocs = (await getDocs(collection(userRef, "days"))).docs;
  const settingsDocs = (await getDocs(collection(userRef, "settings"))).docs;
  const documents = [...dayDocs, ...settingsDocs];

  for (let start = 0; start < documents.length; start += BATCH_LIMIT) {
    const batch = writeBatch(db);
    documents.slice(start, start + BATCH_LIMIT).forEach((document) => batch.delete(document.ref));
    await batch.commit();
  }
  return documents.length;
}

async function deleteAccount(user) {
  try {
    await deleteUser(user);
  } catch (error) {
    if (error.code !== "auth/requires-recent-login") throw error;
    // Firebase asks for a recent sign-in before deleting an account: sign in again, then retry.
    setStatus("Please sign in again to confirm the deletion.");
    await reauthenticateWithPopup(user, provider);
    await deleteUser(user);
  }
}

signInButton.addEventListener("click", async () => {
  setBusy(true);
  setStatus("");
  try {
    await signInWithPopup(auth, provider);
  } catch (error) {
    if (error.code !== "auth/popup-closed-by-user" && error.code !== "auth/cancelled-popup-request") {
      setStatus("Sign-in failed. Try again.");
    }
  } finally {
    setBusy(false);
  }
});

signOutButton.addEventListener("click", async () => {
  setBusy(true);
  try {
    await signOut(auth);
    setStatus("You are signed out. Nothing was deleted.");
  } finally {
    setBusy(false);
  }
});

confirmButton.addEventListener("click", async () => {
  const user = auth.currentUser;
  if (!user || busy) return;

  setBusy(true);
  setStatus("Deleting…");
  try {
    const deletedCount = await deleteSyncedData(user.uid);
    await deleteAccount(user);
    setStatus(
      deletedCount > 0
        ? "Your synced data and sign-in account have been deleted. The data on your phone is not affected."
        : "No synced data was found. The sign-in account has been deleted."
    );
  } catch (error) {
    console.error(error);
    setStatus("Deletion failed. Try again. Nothing else has been changed.");
  } finally {
    setBusy(false);
  }
});

// Fires on sign-in, sign-out and account deletion, so the buttons always match the account.
onAuthStateChanged(auth, () => render());
render();
