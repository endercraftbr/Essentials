package com.earth2me.essentials.commands.essentials;

import com.earth2me.essentials.CommandSource;
import com.earth2me.essentials.Essentials;
import com.earth2me.essentials.commands.EssentialsTreeNode;
import com.earth2me.essentials.commands.NotEnoughArgumentsException;
import com.earth2me.essentials.kits.KitCooldownMigration;
import com.earth2me.essentials.utils.NumberUtil;
import com.google.common.collect.Lists;
import net.ess3.api.TranslatableException;

import java.util.Collections;
import java.util.List;

public class MigrateKitCooldownsCommand extends EssentialsTreeNode {
    public MigrateKitCooldownsCommand() {
        super("migratekitcooldowns");
    }

    @Override
    protected void run(final CommandSource sender, final String commandLabel, final String[] args) throws Exception {
        if (!(ess instanceof Essentials)) {
            throw new IllegalStateException("Kit cooldown migration requires Essentials.");
        }

        final Essentials essentials = (Essentials) ess;
        if (args.length > 0 && "status".equalsIgnoreCase(args[0])) {
            essentials.getKitCooldownMigration().sendStatus(sender);
            return;
        }
        if (args.length > 1) {
            throw new NotEnoughArgumentsException();
        }

        final int batchSize = args.length == 0 ? KitCooldownMigration.DEFAULT_BATCH_SIZE : parseBatchSize(args[0]);
        essentials.getKitCooldownMigration().start(sender, batchSize);
    }

    private int parseBatchSize(final String input) throws Exception {
        if (!NumberUtil.isPositiveInt(input)) {
            throw new TranslatableException("kitCooldownMigrationInvalidBatch", KitCooldownMigration.MAX_BATCH_SIZE);
        }

        final int batchSize = Integer.parseInt(input);
        if (batchSize > KitCooldownMigration.MAX_BATCH_SIZE) {
            throw new TranslatableException("kitCooldownMigrationInvalidBatch", KitCooldownMigration.MAX_BATCH_SIZE);
        }
        return batchSize;
    }

    @Override
    protected List<String> tabComplete(final CommandSource sender, final String commandLabel, final String[] args) {
        if (args.length == 1) {
            return Lists.newArrayList("status", "1000", "5000", "10000");
        }
        return Collections.emptyList();
    }
}
