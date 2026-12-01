package uttt.ai;

/**
 * Receives progress reports while {@link MctsAgent} searches, for example to show a live count of
 * simulated games. It is called on the thread that runs the search, so it should return quickly.
 */
@FunctionalInterface
public interface SearchListener {

    /** A listener that ignores all reports. */
    SearchListener NONE = (iterations, done) -> {};

    /**
     * Called every 1,000 iterations and once more when the search ends.
     *
     * @param iterations the number of completed iterations (simulated games) so far
     * @param done whether the search has finished; the last call always has {@code done == true}
     */
    void onProgress(int iterations, boolean done);
}
