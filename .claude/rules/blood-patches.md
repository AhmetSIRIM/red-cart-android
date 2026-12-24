---
paths:
  - "blood/android/native/**"
  - "app/src/main/java/org/bloodlang/**"
---

# Blood patches

- Change a file copied from Blood only to work around a problem that Blood still has. First check Blood's
  latest `dev` branch, issues and pull requests, and open an issue if nobody has reported the problem.
  Once a Blood release has the fix, delete the workaround and its comments.

  Why: Blood changes fast, and a workaround that is no longer needed can break Blood's own fix.

- Put this comment above every such change, with a new number for each problem. If one problem needs
  changes in several places, repeat only the first line at the other places.

  ```java
  // RED-CART-BLOOD-PATCH-1
  //
  // What this patch does: ...
  //
  // What this patch affects, side effects included: ...
  //
  // Remove this patch when Blood fixes: <full URL of the Blood issue>
  ```

  Why: a Blood upgrade overwrites the copied files, and the comments show what to apply again. They also
  make patches easy to follow: `.github/workflows/blood-issues.yml` checks these URLs on a schedule and
  fails when an issue is closed.
