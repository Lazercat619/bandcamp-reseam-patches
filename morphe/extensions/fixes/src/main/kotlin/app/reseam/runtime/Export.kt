package app.reseam.runtime

/** Lets the sources shared with the Reseam patches compile. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class Export
