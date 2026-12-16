# Journal des décisisons

## 2026-12-04 - Socle technique

- **Cache : Caffeine.
- **Invalidation** : @TransactionalEvenListerner(AFTER_COMMIT) + events métier.
- **Profils** : spring.profiles.default=dev dans le central