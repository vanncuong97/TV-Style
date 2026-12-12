/* Projectivy API v1 wire adapter. See NOTICE.md. */
package tv.projectivy.plugin.wallpaperprovider.api;
import android.os.Parcel;
import android.os.Parcelable;

// This plugin subscribes to TIME_ELAPSED only (wire marker 1).
public final class Event implements Parcelable {
    public final int kind;
    public Event(int kind) { this.kind = kind; }
    public int describeContents() { return 0; }
    public void writeToParcel(Parcel out, int flags) { out.writeInt(kind); }
    public static final Parcelable.Creator<Event> CREATOR = new Parcelable.Creator<Event>() {
        public Event createFromParcel(Parcel in) { return new Event(in.readInt()); }
        public Event[] newArray(int n) { return new Event[n]; }
    };
}
