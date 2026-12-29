@file:JvmName("MessageSwipe")

package app.bandcamp.fixes

import android.content.res.Resources
import android.os.Bundle
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import androidx.recyclerview.widget.RecyclerView
import app.reseam.runtime.Export
import com.bandcamp.android.root.RootActivity
import com.bandcamp.fanapp.home.data.StoryGroup
import com.bandcamp.fanapp.home.data.story.InboxMessageStory
import kotlin.math.abs

private const val DIRECT = "d"

private const val SLIDE_OUT_MILLIS = 120L

/** Long enough for the screen's own loading to have started. */
private const val PRELOAD_DELAY_MILLIS = 500L

/** An older page is loaded when the open entry is this close to the end of the inbox. */
private const val PRELOAD_DISTANCE = 5

/** The token of the last message opened. One artist can have several inbox entries. */
private var openedToken: String? = null

private var pagedAtSize = -1

/** While a swipe replaces a screen, the app's own fragment animations are off. */
private var replacing = false

/** The slide of the incoming screen. */
private var incoming: Animation? = null

/** Notes which inbox row was tapped. */
@Export
fun rememberOpened(row: g7.p) {
    try {
        openedToken = row.U?.messageToken?.toString()
    } catch (failure: Throwable) {
        logFailure("Noting the opened message", failure)
    }
}

/** Lets a horizontal swipe on a message screen open the previous or next message in the inbox. */
@Export
fun watchSwipes(screen: s8.d, view: View?) {
    try {
        val activity = screen.H3() ?: return
        val list = view?.findViewById<View>(viewId(activity, "recycler_view")) as? RecyclerView ?: return
        list.m(SwipeListener(screen, view, list))
        loadOlder(screen)
        view.postDelayed({ preloadNeighbours(screen, view) }, PRELOAD_DELAY_MILLIS)
    } catch (failure: Throwable) {
        logFailure("Watching for message swipes", failure)
    }
}

/**
 * The animation of a fragment while a swipe replaces one, or null for the app's own. Only the new message slides in.
 * Everything else is hidden at once: a screen still animating when it is removed stays drawn until the end.
 */
@Export
fun swipeAnimation(fragment: Any?, enter: Boolean): Animation? {
    if (!replacing) return null
    val slide = incoming
    if (slide != null && enter && (fragment is i7.e || fragment is i7.j)) return slide
    return AlphaAnimation(0f, 0f).apply { duration = 0 }
}

private fun inbox(): List<InboxMessageStory> =
    ab.c.o().z(StoryGroup.MESSAGES).orEmpty().filterIsInstance<InboxMessageStory>()

private fun InboxMessageStory.isDirect() = messageToken.messageClass == DIRECT

/** Whether this entry opens the given screen. */
private fun InboxMessageStory.opens(screen: s8.d): Boolean {
    val arguments = screen.V0() ?: return false
    return when (screen) {
        is i7.j -> isDirect() && messageToken.toString() == arguments.getString("message_token")
        is i7.e -> !isDirect() && bandInfo.id == arguments.getLong("band_id")
        else -> false
    }
}

/** The position of the open screen's entry, or -1. */
private fun position(entries: List<InboxMessageStory>, screen: s8.d): Int {
    val remembered = entries.indexOfFirst { it.messageToken.toString() == openedToken && it.opens(screen) }
    return if (remembered >= 0) remembered else entries.indexOfFirst { it.opens(screen) }
}

private fun loadOlder(screen: s8.d) {
    val entries = inbox()
    val index = position(entries, screen)
    if (index < 0 || entries.size - index > PRELOAD_DISTANCE || entries.size == pagedAtSize) return
    pagedAtSize = entries.size
    ab.c.o().u(StoryGroup.MESSAGES)
}

/** The entry [step] down the inbox, skipping entries that open the same screen. */
private fun neighbourStory(screen: s8.d, step: Int): InboxMessageStory? {
    val entries = inbox()
    var index = position(entries, screen)
    if (index < 0) return null
    do {
        index += step
    } while (index in entries.indices && entries[index].opens(screen))
    return entries.getOrNull(index)
}

private fun preloadNeighbours(screen: s8.d, root: View) {
    try {
        val activity = screen.H3() as? RootActivity ?: return
        if (!isInFront(activity, screen, root)) return
        preload(screen, -1)
        preload(screen, 1)
    } catch (failure: Throwable) {
        logFailure("Preloading messages", failure)
    }
}

/** Only artists' messages, as fetching a direct message might mark it read. */
private fun preload(screen: s8.d, step: Int) {
    try {
        val story = neighbourStory(screen, step) ?: return
        if (story.isDirect() || !com.bandcamp.shared.platform.a.h().a()) return
        val band = story.bandInfo
        preloadMessages(band.id, band.imageId ?: 0L, band.name)
    } catch (failure: Throwable) {
        logFailure("Preloading messages", failure)
    }
}

/** A neighbouring inbox entry and what is needed to open it. */
private class Neighbour(val story: InboxMessageStory, val target: Class<out s8.d>, val arguments: Bundle)

/** What a swipe opens. Null if nothing should happen. */
private fun neighbour(activity: RootActivity, screen: s8.d, step: Int): Neighbour? {
    val story = neighbourStory(screen, step) ?: return null

    if (!com.bandcamp.shared.platform.a.h().a()) {
        ab.c.G().M(activity)
        return null
    }
    val band = story.bandInfo
    val imageId = band.imageId ?: 0L
    val arguments = Bundle()
    val target: Class<out s8.d> = if (story.isDirect()) {
        i7.j.e4(arguments, story.bandId, band.name, imageId, story.messageToken, false)
        i7.j::class.java
    } else {
        i7.e.b4(arguments, band.id, band.name, imageId)
        i7.e::class.java
    }
    return Neighbour(story, target, arguments)
}

/** Still the screen in front, so Back or another screen hasn't got there first. */
private fun isInFront(activity: RootActivity, screen: s8.d, root: View) =
    root.isAttachedToWindow && !activity.isFinishing && screen.H3() != null && activity.A1() === screen

/**
 * Slides the screen out and replaces it with its neighbour. [done] runs once another swipe can start, which is never
 * after the screen has been replaced.
 */
private fun openNeighbour(screen: s8.d, root: View, step: Int, done: () -> Unit) {
    try {
        val activity = screen.H3() as? RootActivity
        val next = if (activity != null && isInFront(activity, screen, root)) neighbour(activity, screen, step) else null
        if (activity == null || next == null) {
            done()
            return
        }
        root.animate()
            .translationX(-step * root.width.toFloat())
            .setDuration(SLIDE_OUT_MILLIS)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction { replace(activity, screen, root, step, next, done) }
    } catch (failure: Throwable) {
        logFailure("Opening the neighbouring message", failure)
        root.translationX = 0f
        done()
    }
}

private fun replace(
    activity: RootActivity,
    screen: s8.d,
    root: View,
    step: Int,
    next: Neighbour,
    done: () -> Unit,
) {
    try {
        if (!isInFront(activity, screen, root)) {
            done()
            return
        }
        val slide = if (step < 0) {
            android.R.anim.slide_in_left
        } else {
            activity.resources.getIdentifier("slide_in_right", "anim", activity.packageName)
        }
        val animation = AnimationUtils.loadAnimation(activity, slide)
        screen.D3()

        ab.c.o().P(next.story)
        ab.c.u().u(next.story, true)
        openedToken = next.story.messageToken.toString()
        // Both calls load their animations before they return.
        try {
            replacing = true
            screen.U3()
            incoming = animation
            activity.I1(next.target, -1, next.arguments)
        } finally {
            replacing = false
            incoming = null
        }
    } catch (failure: Throwable) {
        logFailure("Opening the neighbouring message", failure)
        root.translationX = 0f
        done()
    }
}

/** Takes over a touch once it is clearly horizontal, so the list still scrolls and its rows still click. */
private class SwipeListener(private val screen: s8.d, private val root: View, list: RecyclerView) : RecyclerView.u {
    private val touchSlop = ViewConfiguration.get(list.context).scaledTouchSlop
    private val minDistance = 64 * Resources.getSystem().displayMetrics.density
    private val minFling = 400 * Resources.getSystem().displayMetrics.density

    private var velocity: VelocityTracker? = null
    private var startX = 0f
    private var startY = 0f
    private var tracking = false

    /** 0 until the swipe is claimed, then 1 for leftwards (older) or -1 for rightwards (newer). */
    private var step = 0
    private var opening = false

    override fun c(list: RecyclerView, event: MotionEvent): Boolean = try {
        handle(list, event)
        step != 0
    } catch (failure: Throwable) {
        logFailure("Reading a message swipe", failure)
        reset()
        false
    }

    override fun a(list: RecyclerView, event: MotionEvent) {
        try {
            handle(list, event)
        } catch (failure: Throwable) {
            logFailure("Reading a message swipe", failure)
            reset()
        }
    }

    override fun e(disallow: Boolean) {
        // Something inside the list, such as a text selection, wants the touch.
        if (disallow) reset()
    }

    private fun handle(list: RecyclerView, event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                reset()
                tracking = !opening
                startX = event.x
                startY = event.y
                velocity = VelocityTracker.obtain().apply { addMovement(event) }
            }
            MotionEvent.ACTION_MOVE -> if (tracking) {
                velocity?.addMovement(event)
                if (step == 0) claim(list, event)
            }
            MotionEvent.ACTION_UP -> {
                if (tracking && step != 0) release(list, event)
                reset()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> reset()
        }
    }

    private fun claim(list: RecyclerView, event: MotionEvent) {
        val x = event.x - startX
        val y = abs(event.y - startY)
        val horizontal = abs(x) > touchSlop && abs(x) > 2 * y
        // Scrolling or a long press got there first. 1 is SCROLL_STATE_DRAGGING.
        if (list.scrollState == 1 || (y > touchSlop && !horizontal) ||
            event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout()
        ) {
            tracking = false
        } else if (horizontal) {
            step = if (x < 0) 1 else -1
            list.parent?.requestDisallowInterceptTouchEvent(true)
            preload(screen, step)
        }
    }

    private fun release(list: RecyclerView, event: MotionEvent) {
        val tracker = velocity ?: return
        tracker.addMovement(event)
        tracker.computeCurrentVelocity(1000)
        // Both are positive in the direction of the swipe.
        val distance = (startX - event.x) * step
        val speed = -tracker.xVelocity * step
        if (distance <= 0 || speed <= -minFling || (distance < minDistance && speed < minFling)) return
        val direction = step
        opening = true
        // Replacing the screen removes this list, which can't happen while it is handling the touch.
        val posted = list.post { openNeighbour(screen, root, direction) { opening = false } }
        if (!posted) opening = false
    }

    private fun reset() {
        tracking = false
        step = 0
        velocity?.recycle()
        velocity = null
    }
}
