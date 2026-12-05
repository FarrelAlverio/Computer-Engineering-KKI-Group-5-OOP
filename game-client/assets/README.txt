YEEZKI Selection UI - copy this folder into game-client/assets.
All controls are separate PNGs. Character portraits are extracted from the first idle frame of the existing five spritesheets. Weapon icons are cut from the original mockup; panels and labels are newly built to match the palette. Layout preview is not an interactive screen.
Suggested logic: each player selects costume, clicks YES, selects guitar/saxophone/mic, clicks SET UP. Enable START GAME only when both players are ready. Changing a choice clears that player ready flag. Use Scene2D ImageButton and TextureRegionDrawable. Use nearest filtering.
Example path: YEEZKI_Selection/buttons/yes.png
