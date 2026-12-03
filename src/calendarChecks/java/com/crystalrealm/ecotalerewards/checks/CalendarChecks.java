package com.crystalrealm.ecotalerewards.checks;

import com.crystalrealm.ecotalerewards.calendar.*;
import com.crystalrealm.ecotalerewards.commands.RewardsCommandCollection;
import com.crystalrealm.ecotalerewards.config.*;
import com.crystalrealm.ecotalerewards.gui.RewardItems;
import com.crystalrealm.ecotalerewards.gui.AdminRewardsGui;
import com.crystalrealm.ecotalerewards.gui.CalendarEditorDraft;
import com.crystalrealm.ecotalerewards.gui.RewardItemSearch;
import com.crystalrealm.ecotalerewards.lang.LangManager;
import com.crystalrealm.ecotalerewards.model.PlayerRewardData;
import com.crystalrealm.ecotalerewards.storage.JsonRewardStorage;
import com.hypixel.hytale.server.core.command.system.*;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;

import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CalendarChecks {
    private static int assertions;
    private static final LocalDate TODAY = LocalDate.now();

    public static void main(String[] args) throws Exception {
        try { run(args); }
        catch (Throwable failure) {
            System.out.println("CHECK FAILURE: " + failure.getClass().getName() + ": " + failure.getMessage());
            failure.printStackTrace(System.out);
            System.exit(1);
        }
    }

    private static void run(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Path dir = Files.createTempDirectory(root.resolve("build"), "calendar-checks-");
        JsonRewardStorage storage = new JsonRewardStorage(dir);
        storage.initialize();
        UUID uuid = UUID.randomUUID();
        PlayerRewardData data = storage.loadOrCreate(uuid);
        data.setCurrentDay(17);
        data.setStreak(12);
        data.setLongestStreak(35);
        data.addClaimedDay(1);
        data.addClaimedDay(4);
        data.setTotalClaimed(240);
        data.setLastLoginDate(TODAY.minusDays(3));
        data.setLastClaimDate(TODAY);
        data.setPendingReturnReward(true);
        data.setAbsenceDays(9);
        data.setSessionJoinTime(123456789L);
        data.recordClaimToday(TODAY);
        storage.savePlayer(uuid);

        check("calendar reset succeeds", CalendarResetService.reset(storage, uuid, TODAY));
        check("day becomes one", data.getCurrentDay() == 1);
        check("calendar claim marks cleared", data.getClaimedDays().isEmpty());
        check("streak preserved", data.getStreak() == 12);
        check("record streak preserved", data.getLongestStreak() == 35);
        check("all-time claims preserved", data.getTotalClaimed() == 240);
        check("last login preserved", data.getLastLoginDate().equals(TODAY.minusDays(3)));
        check("last claim preserved", data.getLastClaimDate().equals(TODAY));
        check("return reward preserved", data.isPendingReturnReward() && data.getAbsenceDays() == 9);
        check("session time preserved", data.getSessionJoinTime() == 123456789L);
        check("daily counter preserved", data.getClaimsToday(TODAY) == 1);
        CalendarService calendar = new CalendarService(new RewardsConfig());
        check("reset does not bypass same-day claim gate", !calendar.canClaim(data, TODAY));
        storage.evict(uuid);
        data = storage.loadOrCreate(uuid);
        check("day reset persisted", data.getCurrentDay() == 1);
        check("statistics survive disk reload", data.getStreak() == 12 && data.getLongestStreak() == 35 && data.getTotalClaimed() == 240);
        check("pending restart survives disk reload", TODAY.equals(data.getCalendarResetDate()));
        check("daily claim gate survives disk reload", !calendar.canClaim(data, TODAY));
        int absence = calendar.processLogin(data, TODAY.plusDays(1));
        check("offline reset first login remains day one", data.getCurrentDay() == 1);
        check("restart marker consumed on login", data.getCalendarResetDate() == null);
        check("real absence returned for existing streak/return rules", absence == 3);
        calendar.processLogin(data, TODAY.plusDays(2));
        check("next normal login advances to day two", data.getCurrentDay() == 2);

        data.setLastLoginDate(TODAY);
        data.restartCalendar(TODAY);
        calendar.markClaimed(data, 1, TODAY);
        check("claim consumes restart marker", data.getCalendarResetDate() == null);
        calendar.processLogin(data, TODAY.plusDays(1));
        check("claim then next login advances normally", data.getCurrentDay() == 2);
        check("unknown UUID cannot create a reward record", !CalendarResetService.reset(storage, UUID.randomUUID(), TODAY));

        Path legacy = dir.resolve("players").resolve(UUID.randomUUID() + ".json");
        UUID legacyId = UUID.fromString(legacy.getFileName().toString().replace(".json", ""));
        Files.writeString(legacy, "{\"currentDay\":9,\"streak\":7,\"longestStreak\":11,\"totalClaimed\":99,\"claimedDays\":[1,2]}");
        PlayerRewardData old = storage.loadOrCreate(legacyId);
        check("old JSON needs no reset marker", old.getCurrentDay() == 9 && old.getCalendarResetDate() == null);
        check("legacy totals not inflated by deserialization", old.getTotalClaimed() == 99);
        check("legacy record can be reset safely", CalendarResetService.reset(storage, legacyId, TODAY) && old.getStreak() == 7 && old.getTotalClaimed() == 99);

        JsonRewardStorage failing = new JsonRewardStorage(dir) {
            @Override public boolean savePlayerChecked(UUID id) { return false; }
        };
        failing.initialize();
        PlayerRewardData rollback = failing.loadOrCreate(legacyId);
        rollback.setCurrentDay(8);
        rollback.addClaimedDay(6);
        int before = rollback.getTotalClaimed();
        check("failed save reports failure", !CalendarResetService.reset(failing, legacyId, TODAY));
        check("failed save restores calendar", rollback.getCurrentDay() == 8 && rollback.isClaimedDay(6));
        check("failed save keeps statistics", rollback.getTotalClaimed() == before && rollback.getStreak() == 7);
        UUID corruptId = UUID.randomUUID();
        Path corruptFile = dir.resolve("players").resolve(corruptId + ".json");
        Files.writeString(corruptFile, "corrupt old record");
        check("unreadable data fails closed", !CalendarResetService.reset(storage, corruptId, TODAY));
        check("unreadable data is not overwritten", Files.readString(corruptFile).equals("corrupt old record"));

        check("plain item quantity parsed", RewardItems.parse("Ingredient_Bar_Iron:25").quantity() == 25);
        check("namespaced item quantity parsed", RewardItems.parse("example:Crystal_Dust:12").itemId().equals("example:Crystal_Dust"));
        check("namespaced item without count preserved", RewardItems.parse("example:Crystal_Dust").itemId().equals("example:Crystal_Dust"));
        String name = RewardItems.resolveName("Ingredient_Void_Essence", "en-US", id -> "game.name", (locale, key) -> "Void Essence");
        check("actual translated name used", name.equals("Void Essence"));
        check("localized client name used", RewardItems.resolveName("id", "ru-RU", id -> "key", (locale, key) -> locale.equals("ru-RU") ? "Эссенция пустоты" : "Void Essence").equals("Эссенция пустоты"));
        check("missing locale falls back to English", RewardItems.resolveName("id", "xx-XX", id -> "key", (locale, key) -> locale.equals("en-US") ? "Iron Ingot" : null).equals("Iron Ingot"));
        check("unknown item has readable fallback", RewardItems.resolveName("example:Crystal_Dust", "en-US", id -> null, (locale, key) -> null).equals("Crystal Dust"));
        check("long actual names are not truncated", RewardItems.resolveName("id", "en-US", id -> "key", (locale, key) -> "A Very Long Modded Item Name").equals("A Very Long Modded Item Name"));
        UICommandBuilder builder = new UICommandBuilder();
        List<String> entries = new ArrayList<>();
        for (int i = 1; i <= 25; i++) entries.add("Test_Item_" + i + ":" + i);
        RewardItems.render(builder, "#List", "TestRow", entries, "en-US");
        long rowCount = Arrays.stream(builder.getCommands()).filter(c -> c.type == CustomUICommandType.AppendInline).count();
        check("all 25 item rows rendered", rowCount == 25);

        ConfigManager configs = new ConfigManager(dir.resolve("config"));
        configs.loadOrCreate();
        LangManager lang = new LangManager(dir.resolve("lang"));
        lang.load("en");
        RewardsCommandCollection commands = new RewardsCommandCollection(configs, lang, calendar, null, null, null, null, storage, "1.2.13");
        AbstractCommand reset = commands.getSubCommands().get("resetcalendar");
        check("calendar reset command registered", reset != null);
        AtomicBoolean admin = new AtomicBoolean(true);
        List<Object> messages = new ArrayList<>();
        CommandSender sender = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class[]{CommandSender.class}, (proxy, method, values) -> {
            return switch (method.getName()) {
                case "getUuid" -> UUID.fromString("00000000-0000-0000-0000-000000000001");
                case "getUsername" -> "calendar-test-admin";
                case "hasPermission" -> admin.get();
                case "sendMessage" -> { messages.add(values[0]); yield null; }
                case "toString" -> "calendar-test-admin";
                default -> method.getReturnType() == boolean.class ? false : null;
            };
        });
        old.setCurrentDay(12);
        invoke(reset, sender, "/rewards resetcalendar " + legacyId);
        check("unconfirmed command changes nothing", old.getCurrentDay() == 12 && !messages.isEmpty());
        invoke(reset, sender, "/rewards resetcalendar " + legacyId + " confirm");
        check("confirmed command resets calendar", old.getCurrentDay() == 1);
        check("confirmed command preserves streak/statistics", old.getStreak() == 7 && old.getTotalClaimed() == 99);
        old.setCurrentDay(12);
        admin.set(false);
        invoke(reset, sender, "/rewards resetcalendar " + legacyId + " confirm");
        check("non-admin cannot reset", old.getCurrentDay() == 12);
        admin.set(true);
        invoke(reset, sender, "/rewards resetcalendar " + legacyId + " confirm extra");
        check("malformed request cannot reset", old.getCurrentDay() == 12);

        String ui = Files.readString(root.resolve("src/main/resources/Common/UI/Custom/Pages/CrystalRealm_EcoTaleRewards_CalendarPanel.ui"));
        for (int i = 1; i <= 30; i++) check("day " + i + " has details button", ui.contains("#Day" + i + "Details "));
        check("details has a scrollable full list", ui.contains("Group #DetailsItems { FlexWeight: 1; LayoutMode: TopScrolling;"));
        verifyEditor(root, configs, lang);
        System.out.println("PASS: " + assertions + " calendar/item/reset checks");
    }

    private static void verifyEditor(Path root, ConfigManager configs, LangManager lang) throws Exception {
        RewardsConfig.DayRewardEntry source = new RewardsConfig.DayRewardEntry();
        source.setCoins(12.75);
        source.setItems(new ArrayList<>(List.of("Ingredient_Bar_Iron:3", "Weapon_Sword_Iron:1")));
        CalendarEditorDraft first = new CalendarEditorDraft(source);
        check("draft retains fractional coins", first.coins().equals("12.75"));
        check("opening editor does not mark dirty", !first.isDirty());
        first.capture("99.25", "45", "New description", "say first; say second");
        first.add("example:Crystal_Dust", 8);
        check("staged item does not alter live rewards", source.getItems().size() == 2 && source.getCoins() == 12.75);
        first.capture(null, null, null, null);
        check("selection event cannot blank form fields", first.coins().equals("99.25") && first.commands().equals("say first; say second"));
        first.remove(1);
        check("specific reward removed, not last", first.items().equals(List.of("Ingredient_Bar_Iron:3", "example:Crystal_Dust:8")));
        Map<Integer, CalendarEditorDraft> drafts = new HashMap<>();
        drafts.put(1, first);
        drafts.put(2, new CalendarEditorDraft(new RewardsConfig.DayRewardEntry()));
        drafts.get(2).capture("5", "10", "Day two", "");
        check("switching days preserves independent drafts", drafts.get(1).coins().equals("99.25") && drafts.get(2).coins().equals("5"));
        RewardsConfig.DayRewardEntry saved = first.toEntry();
        check("save keeps all edited fields", saved.getCoins() == 99.25 && saved.getXP() == 45 && saved.getDescription().equals("New description"));
        check("save parses semicolon commands", saved.getCommands().equals(List.of("say first", "say second")));
        check("save preserves namespaced item IDs", saved.getItems().get(1).equals("example:Crystal_Dust:8"));
        saved.getItems().clear();
        check("saved entry and draft have independent lists", first.items().size() == 2);
        first.markSaved();
        check("save clears pending status", !first.isDirty());
        for (String invalid : List.of("NaN", "Infinity", "-1", "abc", "")) {
            first.capture(invalid, "0", "", "");
            boolean rejected = false;
            try { first.toEntry(); } catch (IllegalArgumentException expected) { rejected = true; }
            check("invalid coins rejected: " + invalid, rejected);
        }
        for (String invalid : List.of("1.5", "-1", "2147483648", "")) {
            first.capture("0", invalid, "", "");
            boolean rejected = false;
            try { first.toEntry(); } catch (IllegalArgumentException expected) { rejected = true; }
            check("invalid XP rejected: " + invalid, rejected);
        }
        boolean badQuantity = false;
        try { first.add("Iron", 0); } catch (IllegalArgumentException expected) { badQuantity = true; }
        check("zero quantity rejected without editing items", badQuantity && first.items().size() == 2);

        List<RewardItemSearch.Item> catalog = new ArrayList<>();
        for (int i = 0; i < 100; i++) catalog.add(new RewardItemSearch.Item("Item_" + i, "Предмет " + i));
        RewardItemSearch.Page page = RewardItemSearch.find(catalog, "", 0);
        check("picker sends at most 32 entries", page.items().size() == 32 && page.total() == 100 && page.pages() == 4);
        check("last page has remaining entries", RewardItemSearch.find(catalog, "", 99).items().size() == 4);
        check("negative page clamped", RewardItemSearch.find(catalog, "", -1).index() == 0);
        check("ID search is case insensitive", RewardItemSearch.find(catalog, "ITEM_99", 0).items().get(0).id().equals("Item_99"));
        check("localized name search is case insensitive", RewardItemSearch.find(catalog, "ПРЕДМЕТ 99", 0).items().get(0).id().equals("Item_99"));
        check("no-match search is a valid empty page", RewardItemSearch.find(catalog, "missing", 0).items().isEmpty());

        UIEventBuilder events = new UIEventBuilder();
        AdminRewardsGui.bindCalendarEditorEvents(events);
        var selection = Arrays.stream(events.getEvents()).filter(e -> e.selector.equals("#ItemDD")).findFirst().orElseThrow();
        check("REGRESSION: item selection never locks the client", !selection.locksInterface);
        check("day selection is non-blocking too", Arrays.stream(events.getEvents()).filter(e -> e.selector.equals("#DayDD")).noneMatch(e -> e.locksInterface));
        String adminUi = Files.readString(root.resolve("src/main/resources/Common/UI/Custom/Pages/CrystalRealm_EcoTaleRewards_AdminPanel.ui"));
        for (var event : events.getEvents()) {
            check("bound editor selector exists: " + event.selector, adminUi.contains(event.selector + " "));
            if (event.locksInterface) check("action captures the complete draft: " + event.selector,
                    event.data.contains("@EdCoins") && event.data.contains("@EdXP") && event.data.contains("@EdDesc") && event.data.contains("@EdCommands"));
        }
        check("admin uses stable item rows instead of rebuilding inline UI", adminUi.contains("#EdItem4Remove ") && !adminUi.contains("#ItemRemoveLast "));
        for (String locale : LangManager.SUPPORTED_LANGS)
            check("new editor strings available for " + locale,
                    !lang.getForLang(locale, "gui.admin.search").equals("gui.admin.search"));
        check("checked config save succeeds", configs.saveConfigChecked());
        String oldFile = Files.readString(configs.getConfigPath());
        RewardsConfig.DayRewardEntry invalid = new RewardsConfig.DayRewardEntry();
        invalid.setCoins(Double.NaN);
        configs.getConfig().getCalendar().getDays().put("invalid-test", invalid);
        check("config serialization failure reported", !configs.saveConfigChecked());
        check("failed config save preserves existing file", Files.readString(configs.getConfigPath()).equals(oldFile));
        configs.getConfig().getCalendar().getDays().remove("invalid-test");
    }

    private static void invoke(AbstractCommand command, CommandSender sender, String input) throws Exception {
        var method = command.getClass().getDeclaredMethod("executeAsync", CommandContext.class);
        method.setAccessible(true);
        ((CompletableFuture<?>) method.invoke(command, new CommandContext(command, sender, input))).join();
    }

    private static void check(String label, boolean ok) {
        if (!ok) throw new AssertionError(label);
        assertions++;
        System.out.println("PASS " + label);
    }
}
