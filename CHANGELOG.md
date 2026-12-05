- Added recall widget for unlocked folder entries.
- Added archive profile button, which replaces the delete button when in dev mode
  ([#83](https://github.com/fishstiz/packed_packs/issues/83))
    - The archive button marks the profile as inactive, practically deleting it without deleting the file.
    - **Note**: Mod pack devs that want to remove profiles in user's configs still need to include the archived profile
      file on updates.
- Fixed swap folder actions "unlocked folders only" also applying to locked subfolders
- Fixed duplicate polytone button (26.1 and above) ([#84](https://github.com/fishstiz/packed_packs/issues/84))
- Fixed crash when reading empty json configs ([#85](https://github.com/fishstiz/packed_packs/issues/85))
- Fixed hide incompatible button consuming clicks even when the ribbon is collapsed.

**Packed Packs API**

- Added a scoped event bus to `InitializeEvent.Pre` accessed with `InitializeEvent.Pre#eventBus`. It should only persist
  for the lifetime of the screen instance or until it's replaced when the event is fired again.
    - **Note**: This allows state to be initialized and shared across multiple `ScreenEvent` listeners (registered on
      the scoped event bus) without having to leak said state.
- Added a scoped event bus to `InitializePackEntryEvent`.