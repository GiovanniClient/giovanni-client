package rocket.giovanniclient.client.bootstrap;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.TagValueOutput;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.dungeons.SpiritLeap;
import rocket.giovanniclient.client.features.farming.AutoPestCycle;
import rocket.giovanniclient.client.features.inventorybuttons.EditModeState;
import rocket.giovanniclient.client.features.misc.BingoSplashAlerts;
import rocket.giovanniclient.client.features.render.PlayerTracer;
import rocket.giovanniclient.client.features.render.PokedexMobGlow;
import rocket.giovanniclient.client.features.render.IslandGlowLists;
import rocket.giovanniclient.client.features.render.NamedEntityHide;
import rocket.giovanniclient.client.features.pokedex.MobPokedex;
import rocket.giovanniclient.client.features.pokedex.DexStore;
import rocket.giovanniclient.client.features.updater.RatterScannerChecker;
import rocket.giovanniclient.client.util.ScoreboardUtils;
import rocket.giovanniclient.client.util.TabListUtils;

import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static rocket.giovanniclient.client.GiovanniClientClient.UPDATE_MANAGER;

public final class ClientCustomCommands {
    private static final long SKYBLOCK_YEAR_SECONDS = 446_400L;
    private static final int SKYBLOCK_ANCHOR_YEAR = 534;
    private static final Instant SKYBLOCK_ANCHOR = LocalDateTime.of(2026, 12, 25, 14, 55)
            .atZone(ZoneId.of("Europe/Rome")).toInstant();
    private static final ZoneId DYE_ROTATION_ZONE = ZoneId.systemDefault();
    private static final DateTimeFormatter DYE_ROTATION_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy 'at' HH:mm z", Locale.ENGLISH);
    private static final long LOWBALL_VARIATION_COINS = 1_000_000_000L;
    private static final Pattern PURSE_PATTERN = Pattern.compile("(?i).*\\bPurse:\\s*([\\d,]+).*");
    private static final String[] LOWBALL_TEMPLATES = {
            "lowballing %s best deals!",
            "LB %s",
            "lowb %s quick coins",
            "lowball %s, good offers only",
            "buying items lowballing %s quick",
            "lowballing with %s purse",
            "l0wballling %s fast coins",
            "lowballing %s, fast trades o/",
            "LB %s, visit me",
            "lowball %s, no bad items",
            "lb quick trades, %s purse",
            "lowballing %s, quick deals",
            "lowb %s, buying fast!!!",
            "lowballer with %s",
            " o/ turboballing %s purse",
            "lowballing %s, clean trades",
            "LB %s best offers",
            "lowball %s, quick coins",
            "fastballing, %s purse",
            "lowballing %s, visit me"
    };

    private ClientCustomCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            slash_giovanniclient(dispatcher);
            registerUpdateCheck(dispatcher);
            dispatcher.register(ClientCommands.literal("gio")
                    .then(ClientCommands.literal("splash").executes(context -> {
                        BingoSplashAlerts.preview(Minecraft.getInstance());
                        return 1;
                    }))
                    .then(ClientCommands.literal("dye")
                            .then(ClientCommands.argument("dye", StringArgumentType.greedyString())
                                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(VINCENT_DYES, builder))
                                    .executes(ClientCustomCommands::predictDye))));
            inventorybuttons(dispatcher);
            slash_dumpsidebar(dispatcher);
            slash_dumptab(dispatcher);
            slash_dumpentities(dispatcher);
            slash_tracer(dispatcher);
            slash_lowball(dispatcher);
            slash_ratterscannertestsha256(dispatcher);
        });
    }

    public static void registerSafemode() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerUpdateCheck(dispatcher);
        });
    }

    private static void slash_giovanniclient(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        for (String alias : LocalCommandPolicy.ROOTS) {
            dispatcher.register(ClientCommands.literal(alias).executes(context -> {
                ConfigManager.openConfigScreenFromCommand();
                return 1;
            }).then(ClientCommands.literal("help").executes(context -> {
                        context.getSource().sendFeedback(Component.literal("§e/gio§7: open the configuration. §e/gio dex help§7: show all Pokédex commands."));
                        context.getSource().sendFeedback(Component.literal("§e/gio update-check§7: check for GiovanniClient updates."));
                        context.getSource().sendFeedback(Component.literal("§e/gio splash§7: preview the Bingo Splash alert."));
                        context.getSource().sendFeedback(Component.literal("§e/gio dye <name>§7: show the next 2x/3x rotations with date and time in your computer's timezone."));
                        context.getSource().sendFeedback(Component.literal("§e/gio spiritleap§7: preview the Spirit Leap menu."));
                        context.getSource().sendFeedback(Component.literal("§e/gio farming§7: toggle Farming for this Garden visit. Turns off when you leave."));
                        context.getSource().sendFeedback(Component.literal("§e/gio glow <name|list|remove <name>|clear|off>§7: saved list, up to 10 names per island."));
                        context.getSource().sendFeedback(Component.literal("§e/gio hide <name|list|remove <name>|clear|off>§7: hide mobs."));
                        context.getSource().sendFeedback(Component.literal("§e/gio replaceblock <block> <replacement block>§7, list, remove <block>, clear."));
                        context.getSource().sendFeedback(Component.literal("§e/gio weather <clear|rain|thunder|snow|off>§7: override the weather until you close the game, in all worlds and dimensions."));
                        context.getSource().sendFeedback(Component.literal("§7/gio, /giovanni, /giovanniclient and /zoo always stay local, including on errors."));
                        return 1;
                    })).then(ClientCommands.literal("spiritleap").executes(context -> {
                        SpiritLeap.openPreview(Minecraft.getInstance());
                        return 1;
                    })).then(ClientCommands.literal("farming").executes(context -> AutoPestCycle.toggle()))
                    .then(BlockReplacementCommands.create()).then(WeatherCommands.create())
                    .then(PokedexCommands.create("pokedex")).then(PokedexCommands.create("dex"))
                    .then(ClientCommands.literal("glow")
                    .executes(context -> {
                        context.getSource().sendFeedback(Component.literal("Usage: /gio glow <name|remove <name>|list|clear>"));
                        return 0;
                    })
                    .then(ClientCommands.literal("list").executes(context -> {
                        if (!requireGlowIsland(context)) return 0;
                        List<IslandGlowLists.NameColor> names = PokedexMobGlow.names();
                        context.getSource().sendFeedback(Component.literal("§eGlow — " + PokedexMobGlow.island()
                                + " (" + names.size() + "/" + IslandGlowLists.MAX_NAMES + "):"));
                        if (names.isEmpty()) {
                            context.getSource().sendFeedback(Component.literal("§eGlow list is empty."));
                        } else {
                            for (IslandGlowLists.NameColor entry : names) {
                                context.getSource().sendFeedback(Component.literal(" • " + entry.name())
                                        .withStyle(style -> style.withColor(entry.color())));
                            }
                        }
                        return 1;
                    }))
                    .then(ClientCommands.literal("clear").executes(context -> {
                        if (!requireGlowIsland(context)) return 0;
                        PokedexMobGlow.clearNames();
                        context.getSource().sendFeedback(Component.literal("§cGlow list cleared for " + PokedexMobGlow.island() + "."));
                        return 1;
                    }))
                    .then(ClientCommands.literal("off").executes(context -> {
                        if (!requireGlowIsland(context)) return 0;
                        PokedexMobGlow.clearNames();
                        context.getSource().sendFeedback(Component.literal("§cGlow list cleared for " + PokedexMobGlow.island() + "."));
                        return 1;
                    }))
                    .then(ClientCommands.literal("remove")
                            .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                    .executes(context -> {
                                        if (!requireGlowIsland(context)) return 0;
                                        String name = StringArgumentType.getString(context, "name").trim();
                                        boolean removed = PokedexMobGlow.removeName(name);
                                        context.getSource().sendFeedback(Component.literal(removed
                                                ? "§aRemoved glow name from " + PokedexMobGlow.island() + ": §f" + name
                                                : "§cGlow name not found: §f" + name));
                                        return removed ? 1 : 0;
                                    })))
                    .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                    MobPokedex.entries().stream().map(DexStore.Entry::name), builder))
                            .executes(context -> {
                                if (!requireGlowIsland(context)) return 0;
                                String name = StringArgumentType.getString(context, "name").trim();
                                if (name.isEmpty()) {
                                    context.getSource().sendFeedback(Component.literal("§cEnter a mob name."));
                                    return 0;
                                }
                                IslandGlowLists.AddResult result = PokedexMobGlow.addName(name);
                                switch (result) {
                                    case ADDED -> context.getSource().sendFeedback(Component.literal("§aSaved glow name for " + PokedexMobGlow.island() + ": §f" + name));
                                    case ALREADY_PRESENT -> context.getSource().sendFeedback(Component.literal("§eAlready in glow list: §f" + name));
                                    case FULL -> context.getSource().sendFeedback(Component.literal("§cGlow list is full (" + IslandGlowLists.MAX_NAMES + " names per island)."));
                                }
                                return result == IslandGlowLists.AddResult.FULL ? 0 : 1;
                            })))
                    .then(ClientCommands.literal("hide")
                            .executes(context -> {
                                context.getSource().sendFeedback(Component.literal("Usage: /gio hide <name|remove <name>|list|clear>"));
                                return 0;
                            })
                            .then(ClientCommands.literal("list").executes(context -> {
                                List<String> names = NamedEntityHide.names();
                                if (names.isEmpty()) {
                                    context.getSource().sendFeedback(Component.literal("§eHide list is empty."));
                                } else {
                                    context.getSource().sendFeedback(Component.literal("§eHidden entity names: §f" + String.join(", ", names)));
                                }
                                return 1;
                            }))
                            .then(ClientCommands.literal("clear").executes(context -> {
                                NamedEntityHide.clearNames();
                                context.getSource().sendFeedback(Component.literal("§cHide list cleared."));
                                return 1;
                            }))
                            .then(ClientCommands.literal("off").executes(context -> {
                                NamedEntityHide.clearNames();
                                context.getSource().sendFeedback(Component.literal("§cHide list cleared."));
                                return 1;
                            }))
                            .then(ClientCommands.literal("remove")
                                    .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                            .executes(context -> {
                                                String name = StringArgumentType.getString(context, "name").trim();
                                                boolean removed = NamedEntityHide.removeName(name);
                                                context.getSource().sendFeedback(Component.literal(removed
                                                        ? "§aRemoved hide name: §f" + name
                                                        : "§cHide name not found: §f" + name));
                                                return removed ? 1 : 0;
                                            })))
                            .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                            MobPokedex.entries().stream().map(DexStore.Entry::name), builder))
                                    .executes(context -> {
                                        String name = StringArgumentType.getString(context, "name").trim();
                                        if (name.isEmpty()) {
                                            context.getSource().sendFeedback(Component.literal("§cEnter an entity name."));
                                            return 0;
                                        }
                                        boolean added = NamedEntityHide.addName(name);
                                        context.getSource().sendFeedback(Component.literal(added
                                                ? "§aAdded persistent hide name: §f" + name
                                                : "§eAlready in hide list: §f" + name));
                                        return added ? 1 : 0;
                                    }))));
        }
    }

    private static final List<String> VINCENT_DYES = List.of(
            "Celeste", "Periwinkle", "Holly", "Brick Red", "Secret", "Sangria",
            "Celadon", "Pearlescent", "Midnight", "Necron", "Matcha", "Archfiend",
            "Bone", "Pelt", "Nadeshiko", "Frostbitten", "Iceberg", "Copper",
            "Dark Purple", "Treasure", "Flame", "Fossil", "Nyanza", "Wild Strawberry",
            "Livid", "Emerald", "Mythological", "Mocha", "Byzantium", "Jade",
            "Aquamarine", "Tentacle", "Cyclamen", "Dung", "Mango", "Carmine"
    );

    private static int predictDye(CommandContext<FabricClientCommandSource> context) {
        String requested = StringArgumentType.getString(context, "dye").trim();
        String dye = VINCENT_DYES.stream().filter(name -> name.equalsIgnoreCase(requested)).findFirst().orElse(null);
        if (dye == null) {
            context.getSource().sendFeedback(Component.literal("§cInvalid dye. Choose one of: " + String.join(", ", VINCENT_DYES)));
            return 0;
        }

        Instant now = Instant.now();
        int currentYear = currentSkyBlockYear(now);

        Integer year2x = null;
        Integer year3x = null;
        Instant nextRotationAfter = now;
        for (int year = currentYear; year <= currentYear + 1000 && (year2x == null || year3x == null); year++) {
            Instant rotationStart = skyBlockYearStart(year);
            if (!rotationStart.isAfter(nextRotationAfter)) continue;
            List<String> pool = new ArrayList<>();
            int y0 = year - 1;
            for (int i = 0; i < VINCENT_DYES.size(); i++) {
                if (i % 2 == Math.floorMod(y0, 2)) pool.add(VINCENT_DYES.get(i));
            }
            Collections.shuffle(pool, new Random((long) y0));
            if (pool.get(0).equals(dye) || pool.get(2).equals(dye)) {
                if (year2x == null) year2x = year;
            }
            if (pool.get(1).equals(dye) && year3x == null) year3x = year;
        }

        if (year2x == null || year3x == null) {
            context.getSource().sendFeedback(Component.literal("§cCould not calculate the upcoming rotations for " + dye + "."));
            return 0;
        }

        String rotation3x = formatRotation(year3x);
        String rotation2x = formatRotation(year2x);
        context.getSource().sendFeedback(Component.literal("§e" + dye + "§7 — upcoming rotations (computer timezone):"));
        context.getSource().sendFeedback(Component.literal("§b3x§7: " + rotation3x));
        context.getSource().sendFeedback(Component.literal("§b2x§7: " + rotation2x));
        return 1;
    }

    private static Instant skyBlockYearStart(int year) {
        return SKYBLOCK_ANCHOR.plusSeconds((long) (year - SKYBLOCK_ANCHOR_YEAR) * SKYBLOCK_YEAR_SECONDS);
    }

    private static int currentSkyBlockYear(Instant now) {
        long elapsedSeconds = now.getEpochSecond() - SKYBLOCK_ANCHOR.getEpochSecond();
        return SKYBLOCK_ANCHOR_YEAR + (int) Math.floorDiv(elapsedSeconds, SKYBLOCK_YEAR_SECONDS);
    }

    private static String formatRotation(int year) {
        return "Skyblock Year " + year + " — " + DYE_ROTATION_FORMAT.format(skyBlockYearStart(year).atZone(DYE_ROTATION_ZONE));
    }

    private static boolean requireGlowIsland(CommandContext<FabricClientCommandSource> context) {
        if (PokedexMobGlow.island() != null) return true;
        context.getSource().sendError(Component.literal("Glow: SkyBlock location unknown. Wait for the TAB Area or Catacombs scoreboard."));
        return false;
    }

    private static void slash_dumpsidebar(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("dumpsidebar").executes(context -> {
            List<String> lines = ScoreboardUtils.getCleanedSidebarLines();

            if (lines.isEmpty()) {
                context.getSource().sendFeedback(Component.literal("No scoreboard sidebar currently displayed or it is empty."));
                return 0;
            }

            context.getSource().sendFeedback(Component.literal("--- Scoreboard Sidebar ---"));
            for (String line : lines) context.getSource().sendFeedback(Component.literal(line));
            context.getSource().sendFeedback(Component.literal("--------------------------"));

            return 1;
        }));
    }

    private static void inventorybuttons(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        String[] aliases = {"gioeditbuttons", "inventorybuttons", "neubuttons", "giobuttons"};

        for (String alias : aliases) {
            dispatcher.register(ClientCommands.literal(alias).executes(context -> {
                Minecraft client = Minecraft.getInstance();

                client.execute(() -> {
                    if (client.player != null) {
                        EditModeState.setEditMode(true);
                        client.gui.setScreen(new InventoryScreen(client.player));
                    }
                });

                return 1;
            }));
        }
    }

    private static void slash_dumptab(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("dumptab").executes(ctx -> {
            if (!ConfigManager.getConfig().debugConfig.DEBUG) return 0;

            List<String> lines = TabListUtils.getCleanedLines(true, true);

            if (lines.isEmpty()) {
                ctx.getSource().sendFeedback(Component.literal("No TAB list currently available (not in-world / not connected)."));
                return 0;
            }

            ctx.getSource().sendFeedback(Component.literal("--- TAB (Player List) ---"));
            for (String line : lines) ctx.getSource().sendFeedback(Component.literal(line));
            ctx.getSource().sendFeedback(Component.literal("-------------------------"));

            return 1;
        }));
    }

    private static void slash_dumpentities(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("dumpentities").executes(context -> {
            Minecraft client = Minecraft.getInstance();

            if (client.level == null || client.player == null) {
                context.getSource().sendFeedback(Component.literal("Not in-world / not connected."));
                return 0;
            }

            double radius = 7.0;
            double radiusSquared = radius * radius;
            int count = 0;

            context.getSource().sendFeedback(Component.literal("--- Entity NBT within 7 blocks ---"));

            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity.distanceToSqr(client.player) > radiusSquared) continue;

                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
                entity.saveWithoutId(output);

                String name = entity.getDisplayName().getString();
                String type = entity.getType().toString();
                double distance = Math.sqrt(entity.distanceToSqr(client.player));

                context.getSource().sendFeedback(Component.literal(
                        String.format("[%d] %s (%s) - %.2f blocks", ++count, name, type, distance)
                ));
                context.getSource().sendFeedback(Component.literal(output.buildResult().toString()));
            }

            if (count == 0) {
                context.getSource().sendFeedback(Component.literal("No entities found within 7 blocks."));
            } else {
                context.getSource().sendFeedback(Component.literal("Dumped " + count + " entities."));
            }

            context.getSource().sendFeedback(Component.literal("----------------------------------"));

            return count > 0 ? 1 : 0;
        }));
    }

    private static void slash_tracer(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        String[] aliases = {"tracer", "tracker"};

        for (String alias : aliases) {
            dispatcher.register(ClientCommands.literal(alias)
                    .executes(context -> {
                        context.getSource().sendFeedback(Component.literal("§eUsage: /" + alias + " <on|off|name>"));
                        return 0;
                    })
                    .then(ClientCommands.argument("target", StringArgumentType.greedyString())
                            .executes(context -> {
                                String target = StringArgumentType.getString(context, "target").trim();
                                if (target.equalsIgnoreCase("on")) {
                                    PlayerTracer.trackAll();
                                    context.getSource().sendFeedback(Component.literal("§aTracking all players."));
                                    return 1;
                                }

                                if (target.equalsIgnoreCase("off")) {
                                    PlayerTracer.stop();
                                    context.getSource().sendFeedback(Component.literal("§cPlayer tracer disabled."));
                                    return 1;
                                }

                                PlayerTracer.trackName(target);
                                context.getSource().sendFeedback(Component.literal("§aTracking players containing: §f" + target));
                                return 1;
                            }))
            );
        }
    }

    private static void slash_lowball(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("lowball").executes(context -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) {
                context.getSource().sendFeedback(Component.literal("§cNot in-world / not connected."));
                return 0;
            }

            Long purse = getPurseCoins();
            if (purse == null) {
                context.getSource().sendFeedback(Component.literal("§cCould not find Purse in the sidebar."));
                return 0;
            }

            String message = generateLowballMessage(purse, client.player.getGameProfile().name());
            client.player.connection.sendChat(message);
            return 1;
        }));
    }

    private static Long getPurseCoins() {
        for (String line : ScoreboardUtils.getCleanedSidebarLines()) {
            Matcher matcher = PURSE_PATTERN.matcher(line);
            if (!matcher.matches()) continue;

            try {
                return Long.parseLong(matcher.group(1).replace(",", ""));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    private static String generateLowballMessage(long purse, String playerName) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long displayedPurse = varyLowballPurse(purse, random);
        String amount = formatLowballAmount(displayedPurse, random.nextBoolean());
        String template = LOWBALL_TEMPLATES[random.nextInt(LOWBALL_TEMPLATES.length)];
        String message = String.format(template, amount);

        if (random.nextInt(3) == 0) {
            message += " /visit " + playerName;
        }

        return message;
    }

    private static long varyLowballPurse(long purse, ThreadLocalRandom random) {
        long variation = random.nextLong(LOWBALL_VARIATION_COINS + 1);
        return purse + variation;
    }

    private static String formatLowballAmount(long coins, boolean preferBillions) {
        if (preferBillions && coins >= 1_000_000_000L) {
            return formatOneDecimal(coins / 1_000_000_000.0) + "B";
        }

        if (coins >= 1_000_000L) {
            return Math.round(coins / 1_000_000.0) + "M";
        }

        if (coins >= 1_000L) {
            return Math.round(coins / 1_000.0) + "K";
        }

        return Long.toString(coins);
    }

    private static String formatOneDecimal(double value) {
        String formatted = String.format(Locale.ROOT, "%.1f", value);
        return formatted.endsWith(".0") ? formatted.substring(0, formatted.length() - 2) : formatted;
    }

    private static void registerUpdateCheck(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("gio")
                .then(ClientCommands.literal("update-check").executes(context -> {
                    UPDATE_MANAGER.runUpdateFlow();
                    return 1;
                })));
    }

    private static void slash_ratterscannertestsha256(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommands.literal("ratterscannertestsha256")
                .then(ClientCommands.argument("hash", StringArgumentType.string())
                        .executes(ClientCustomCommands::execute)
                )
        );
    }

    private static int execute(CommandContext<FabricClientCommandSource> context) {
        String hash = StringArgumentType.getString(context, "hash");

        // Validate SHA256 format (64 hex characters)
        if (!hash.matches("[a-fA-F0-9]{64}")) {
            context.getSource().sendFeedback(
                    Component.literal("§cInvalid SHA256 hash format. Expected 64 hexadecimal characters.")
            );
            return 0;
        }

        context.getSource().sendFeedback(
                Component.literal("§7Checking hash with RatterScanner...")
        );

        // Perform async check
        RatterScannerChecker.checkHash(hash)
                .thenAccept(status -> {
                    // Run on render thread for UI
                    Minecraft.getInstance().execute(() -> {
                        String message = switch (status) {
                            case VERIFIED_SAFE -> "§a✓ VERIFIED SAFE";
                            case MALICIOUS -> "§c✗ MALICIOUS / UNSAFE";
                            case UNCHECKED -> "§e⚠ UNCHECKED / PENDING";
                            case ERROR -> "§c✗ API ERROR";
                            case OFF -> "§c✗ RAT CHECK TURNED OFF";
                        };

                        context.getSource().sendFeedback(
                                Component.literal("§7Result: " + message)
                        );
                    });
                })
                .exceptionally(ex -> {
                    Minecraft.getInstance().execute(() -> {
                        context.getSource().sendFeedback(
                                Component.literal("§c✗ Exception: " + ex.getMessage())
                        );
                    });
                    return null;
                });

        return 1; // Success
    }

}
