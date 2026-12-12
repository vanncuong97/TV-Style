/* Projectivy API v1 wire adapter. See NOTICE.md. */
package tv.projectivy.plugin.wallpaperprovider.api;
import android.os.Parcel;
import android.os.Parcelable;

public final class Wallpaper implements Parcelable {
    private final String uri, title, source, author, action;
    private final int type, display;
    public static Wallpaper image(String uri) {
        return new Wallpaper(uri, 0, 1, "TV Style", "https://open-meteo.com/", "Open-Meteo", null);
    }
    Wallpaper(String uri, int type, int display, String title, String source, String author, String action) {
        this.uri = uri; this.type = type; this.display = display;
        this.title = title; this.source = source; this.author = author; this.action = action;
    }
    public int describeContents() { return 0; }
    public void writeToParcel(Parcel out, int flags) {
        out.writeString(uri); out.writeInt(type); out.writeInt(display);
        out.writeString(title); out.writeString(source); out.writeString(author); out.writeString(action);
    }
    public static final Parcelable.Creator<Wallpaper> CREATOR = new Parcelable.Creator<Wallpaper>() {
        public Wallpaper createFromParcel(Parcel in) {
            return new Wallpaper(in.readString(), in.readInt(), in.readInt(),
                    in.readString(), in.readString(), in.readString(), in.readString());
        }
        public Wallpaper[] newArray(int n) { return new Wallpaper[n]; }
    };
}
