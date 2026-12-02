package de.example.riftkingextras.doomscroll.platform;

import de.example.riftkingextras.doomscroll.web.FrameSource;

public interface VideoTexture extends AutoCloseable {

	Object id();

	boolean ready();

	/** Render thread only. Uploads the newest frame when its sequence changed since the last call. */
	void update(FrameSource source);

	@Override
	void close();
}
