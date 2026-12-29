package j7;

import com.bandcamp.android.util.Promise;
import com.bandcamp.shared.data.MessageToken;

/** The messaging API. */
public interface b {
    /** A page of an artist's messages older than {@code before}, or the first page. */
    Promise<Object> f(long bandId, MessageToken before, long imageId, String bandName);
}
