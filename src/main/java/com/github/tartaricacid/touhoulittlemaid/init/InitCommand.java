package com.github.tartaricacid.touhoulittlemaid.init;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.command.arguments.HandleTypeArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class InitCommand {
    public static void init() {
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE,
                Identifier.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "handle_types"),
                HandleTypeArgument.SERIALIZER);
    }
}
