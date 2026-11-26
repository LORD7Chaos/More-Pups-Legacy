package com.lord.more_pups_legacy.command;

import com.lord.more_pups_legacy.gameplay.DogData;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.command.*;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;

public class CommandPupXp extends CommandBase {
    @Override public String getName() { return "pupxp"; }
    @Override public String getUsage(ICommandSender sender) { return "commands.more_pups_legacy.pupxp.usage"; }
    @Override public int getRequiredPermissionLevel() { return 2; }
    @Override public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 2) throw new WrongUsageException(getUsage(sender));
        Entity entity = getEntity(server, sender, args[0]);
        if (!(entity instanceof EntityWolf)) throw new CommandException("commands.more_pups_legacy.pupxp.not_dog");
        int amount = parseInt(args[1], 1);
        EntityWolf pup = (EntityWolf)entity;
        if(!pup.isTamed())throw new CommandException("commands.more_pups_legacy.pupxp.not_tamed");
        DogData.xp(pup,amount);
        sender.sendMessage(new TextComponentTranslation("commands.more_pups_legacy.pupxp.success", amount, DogData.get(pup,"Level")));
    }
    @Override public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable net.minecraft.util.math.BlockPos pos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames()) : Collections.emptyList();
    }
}
