package net.anad.indestructible;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public class IndestructibleCommands {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("indestructible")
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .then(Commands.literal("get")
                                .executes(IndestructibleCommands::executeGet))
                        .then(Commands.literal("set")
                                .then(Commands.argument("hearts", DoubleArgumentType.doubleArg(0.5))
                                        .executes(IndestructibleCommands::executeSet)))));
    }

    private static int executeGet(CommandContext<CommandSourceStack> context) {
        double current = IndestructibleConfig.INSTANCE.heartsPerLevel;
        context.getSource().sendSuccess(
                () -> Component.literal("จำนวน heart ต่อ level up ปัจจุบัน: " + current + " ดวง"), false);
        return 1;
    }

    private static int executeSet(CommandContext<CommandSourceStack> context) {
        double value = DoubleArgumentType.getDouble(context, "hearts");
        IndestructibleConfig.INSTANCE.heartsPerLevel = value;
        IndestructibleConfig.save();
        context.getSource().sendSuccess(
                () -> Component.literal("ตั้งค่า heart ต่อ level up เป็น " + value + " ดวงแล้ว"), true);
        return 1;
    }
}