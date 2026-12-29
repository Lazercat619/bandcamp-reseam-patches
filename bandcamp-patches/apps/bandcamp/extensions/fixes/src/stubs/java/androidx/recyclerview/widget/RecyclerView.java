package androidx.recyclerview.widget;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewGroup;

/** The app's copy, shrunk and renamed. */
public abstract class RecyclerView extends ViewGroup {
    public RecyclerView(Context context) { super(context); }

    public int getScrollState() { throw new UnsupportedOperationException(); }

    /** addOnItemTouchListener */
    public void m(u listener) { throw new UnsupportedOperationException(); }

    /** OnItemTouchListener */
    public interface u {
        /** onTouchEvent */
        void a(RecyclerView list, MotionEvent event);

        /** onInterceptTouchEvent */
        boolean c(RecyclerView list, MotionEvent event);

        /** onRequestDisallowInterceptTouchEvent */
        void e(boolean disallow);
    }
}
