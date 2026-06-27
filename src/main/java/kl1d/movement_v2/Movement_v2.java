package kl1d.movement_v2;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Movement_v2 implements ModInitializer {
	public static final String MOD_ID = "movement_v2";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Hello Fabric world! Initializing Movement_v2 Server Modules...");

		Movement_v2Server serverInitializer = new Movement_v2Server();
		serverInitializer.onInitialize();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
