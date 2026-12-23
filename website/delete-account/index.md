---
layout: page
title: Delete your synced data
permalink: /delete-account/
---

This page deletes the data that **H₂Go!** keeps in the cloud when sync is on, then the Google sign-in account it is stored under. You don’t need the app installed.

The data on your phone is not touched. You can also delete synced data from the app, in the sync settings.

**What gets deleted**

- Your daily records and settings stored in the cloud.
- Your sign-in account for H₂Go! sync.

**What doesn’t**

- The data on your phones and other devices.

<section class="delete-account" aria-labelledby="delete-steps">

<h2 id="delete-steps">How it works</h2>

1. Sign in with the Google account you used for sync.
2. Check what will be deleted, then confirm.

<div class="delete-account-actions">
  <button id="delete-sign-in" class="button" type="button">Sign in with Google</button>
  <p id="delete-account-email" hidden></p>
  <button id="delete-confirm" class="button button-danger" type="button" hidden>Delete my synced data and account</button>
  <button id="delete-cancel" class="button" type="button" hidden>Cancel</button>
</div>

<p id="delete-status" class="delete-account-status" role="status" aria-live="polite"></p>

</section>

<h2>Can’t sign in?</h2>

If you can no longer sign in with the Google account you used for sync, write to <a href="mailto:olivier.patry@gmail.com">olivier.patry@gmail.com</a>, and say which app and which Google account it is.

<script type="module" src="{{ "/assets/delete-account.js" | relative_url }}"></script>
