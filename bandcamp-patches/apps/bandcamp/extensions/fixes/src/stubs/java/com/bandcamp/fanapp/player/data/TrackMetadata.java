package com.bandcamp.fanapp.player.data;

import com.bandcamp.fanapp.collection.data.CollectionTrackURLInfo;

public class TrackMetadata {
    public static class Owned extends TrackMetadata {
        public CollectionTrackURLInfo getURLs() { throw new UnsupportedOperationException(); }
    }

    public static class Playlist extends TrackMetadata {
        public CollectionTrackURLInfo getURLs() { throw new UnsupportedOperationException(); }
    }
}
