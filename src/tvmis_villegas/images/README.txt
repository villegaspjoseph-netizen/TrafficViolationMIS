TVMIS image package
===================

All of the application's artwork lives here so it is easy to find and replace.

Files
-----
tvmis_badge.png        Official TVMIS circular badge (transparent PNG).
                       Used on the dashboard hero and the main sidebar.
login_background.jpg   Night-checkpoint photograph used as the background of
                       both the login frame and the registration frame.
lto_seals.png          Official LTO / DOTr two-seal artwork drawn in the
                       top-right of the login and registration header.

How to change an image
----------------------
1. Open src/tvmis_villegas/images/.
2. Overwrite the file, keeping the same file name.
3. Run the project again.

The Images class (Images.java) loads these files from the classpath when the
application is packaged, and from this folder when running inside NetBeans.
If a file is missing, the screens fall back to their painted artwork, so the
application still starts.

Adding a new image
------------------
1. Copy the file into this folder.
2. Add a constant to Images.java, for example:
       public static final String MY_IMAGE = "my_image.png";
3. Load it with:
       BufferedImage img = Images.load(Images.MY_IMAGE);
       Icon icon = Images.icon(Images.MY_IMAGE, 48);
