package kl1d.movement_v2.client;

import com.mojang.blaze3d.platform.InputConstants;
import kl1d.movement_v2.Movement_v2;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import static kl1d.movement_v2.Movement_v2.LOGGER;

public class Key_Mappings {

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(Movement_v2.MOD_ID, "movement_v2.category")
    );

    public static KeyMapping dash = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.movement_v2.dash",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_G,
                    CATEGORY
            )
    );

    public static void registerKeyMappings() {
        LOGGER.info("Keys Registered");
    }
}
