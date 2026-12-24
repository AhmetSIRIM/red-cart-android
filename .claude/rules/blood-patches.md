---
paths:
  - "blood/android/native/**"
  - "app/src/main/java/org/bloodlang/**"
---

# Blood patches

- Mark every change to a file copied from Blood in this format. The number is the patch's id. When one
  patch touches several places, only the first carries the details; the others carry the title line.

  ```java
  // RED-CART-BLOOD-PATCH-1
  //
  // What: what the change does.
  //
  // Blast radius: what it affects, side effects included.
  //
  // Remove when: what Blood must change first, with the issue link once there is one.
  ```

  Why: a Blood upgrade overwrites these files, and the mark shows what to apply again.

- When Blood fixes the cause, delete the patch: its code and every comment with its id.

  Why: a patch that is no longer needed can hide or break Blood's own fix.
