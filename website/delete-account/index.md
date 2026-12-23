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

<div class="delete-account" markdown="1">

<h2 id="delete-steps">How it works</h2>

1. Sign in with the Google account you used for sync.
2. Check what will be deleted, then confirm.

<p id="delete-account-email" hidden></p>

<div class="delete-account-actions">
  <button id="delete-sign-in" class="button" type="button" hidden><span class="button-icon">{% include lucide-icon-log-in.svg %}</span>Sign in with Google</button>
  <button id="delete-confirm" class="button button-danger" type="button" hidden><span class="button-icon">{% include lucide-icon-database-x.svg %}</span>Delete synced data and account</button>
  <button id="delete-sign-out" class="button button-secondary" type="button" hidden><span class="button-icon">{% include lucide-icon-log-out.svg %}</span>Sign out</button>
</div>

<p id="delete-status" class="delete-account-status" role="status" aria-live="polite"></p>

</div>

<h2>Can’t sign in?</h2>

If you can no longer sign in with the Google account you used for sync, write to <a href="mailto:olivier.patry@gmail.com">olivier.patry@gmail.com</a>, and say which app and which Google account it is.

<script type="module" src="{{ "/assets/delete-account.js" | relative_url }}"></script>
