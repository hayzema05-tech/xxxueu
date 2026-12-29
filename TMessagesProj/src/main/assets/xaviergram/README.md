# Xaviergram visual assets

Original Xaviergram artwork is kept in this Android source tree.

- `icons/`: custom interface icon source files and variants.
- `avatars/`: Xaviergram profile/avatar artwork.
- `banners/`: banners and wide artwork.
- `backgrounds/`: chat and app background artwork.
- `logos/`: logo source files and alternate marks.

These are source assets, not Android resource IDs. When an image is used by the app, add the Android-ready copy to the appropriate resource directory:
- `TMessagesProj/src/main/res/drawable*/` for UI drawables and density-specific image resources.
- `TMessagesProj/src/main/res/drawable-nodpi/` for images that should not be density-scaled.
- `TMessagesProj/src/main/res/mipmap*/` or the existing `res-appicons/` source set for launcher icons.

Keep originals unchanged; do not crop or resize them unless explicitly requested.
