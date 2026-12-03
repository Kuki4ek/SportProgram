Designer asset note

Optional Lottie animation file name: running_animation.json
Expected path: app/src/main/assets/running_animation.json

If the JSON references external images, place them in:
app/src/main/assets/running_animation_images/
Keep all image filenames exactly as referenced by the JSON. Embedded/base64
images or a fully vector animation are preferred.

The Lottie animation, when supplied, is shown on every workout details screen.
If it is not present, the app uses an animated running-person icon. Individual
exercise GIF animations come from each exercise's Animation URL and are shown
in the catalog, task details, and admin exercise management screens.
