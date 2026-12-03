package me.ogbonex.powersmp;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.*;

public final class PowerSMP extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    private final Map<UUID, PlayerLoadout> loadouts = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final List<String> abilities = List.of("momentum", "fortune_touch", "world_breaker");
    private NamespacedKey abilityKey;\n    private NamespacedKey abilityCoreKey;

    @Override public void onEnable() {
        saveDefaultConfig();
        abilityKey = new NamespacedKey(this, "ability_icon");\n        abilityCoreKey = new NamespacedKey(this, "ability_unlock_core");\n        registerAbilityCoreRecipe();
        getServer().getPluginManager().registerEvents(this, this);
        for (String cmd : List.of("powersmp", "ability1", "ability2", "swap")) {
            PluginCommand c = getCommand(cmd);
            if (c != null) { c.setExecutor(this); c.setTabCompleter(this); }
        }
        getLogger().info("Power SMP enabled. Initial ability framework loaded.");
    }

    @Override public void onDisable() { saveAll(); }

    private PlayerLoadout data(Player p) {
        return loadouts.computeIfAbsent(p.getUniqueId(), id -> {
            String first = getConfig().getString("players." + id + ".slot1");
            String second = getConfig().getString("players." + id + ".slot2", "");
            boolean unlocked = getConfig().getBoolean("players." + id + ".second-unlocked", false);
            if (first == null || first.isBlank()) first = pickAvailable(id, null);
            return new PlayerLoadout(first, second, unlocked);
        });
    }

    private String pickAvailable(UUID except, String avoid) {
        List<String> pool = new ArrayList<>(abilities);
        if (getConfig().getBoolean("settings.prevent-duplicate-abilities", true)) {
            Set<String> taken = new HashSet<>();
            loadouts.forEach((id, d) -> { if (!id.equals(except)) { taken.add(d.first); if (!d.second.isBlank()) taken.add(d.second); }});
            pool.removeIf(taken::contains);
        }
        if (avoid != null) pool.remove(avoid);
        return pool.isEmpty() ? null : pool.get(new Random().nextInt(pool.size()));
    }

    private void save(Player p) {
        PlayerLoadout d = data(p);
        String path = "players." + p.getUniqueId() + ".";
        getConfig().set(path + "slot1", d.first);
        getConfig().set(path + "slot2", d.second);
        getConfig().set(path + "second-unlocked", d.secondUnlocked);
        saveConfig();
    }
    private void saveAll() { for (Player p : Bukkit.getOnlinePlayers()) save(p); }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerLoadout d = data(p);
        if (d.first == null) p.sendMessage(ChatColor.RED + "No abilities are available. Ask an admin to add more abilities.");
        else if (!getConfig().contains("players." + p.getUniqueId() + ".slot1")) save(p);
    }
    @EventHandler public void onQuit(PlayerQuitEvent e) { save(e.getPlayer()); }

    @EventHandler public void onSwapHand(PlayerSwapHandItemsEvent e) {
        e.setCancelled(true);
        activate(e.getPlayer(), false);
    }
    @EventHandler public void onInteract(PlayerInteractEvent e) {
        if (!e.getPlayer().isSneaking()) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        e.setCancelled(true);
        activate(e.getPlayer(), true);
    }
    @EventHandler public void onGuiClick(InventoryClickEvent e) {
        if (e.getView().getTitle().equals(ChatColor.DARK_PURPLE + "Power SMP Abilities")) e.setCancelled(true);
    }

    private void activate(Player p, boolean secondary) {
        PlayerLoadout d = data(p);
        if (secondary && !d.secondUnlocked) { p.sendMessage(ChatColor.RED + "Unlock your second slot by crafting an Ability Unlock Core."); return; }
        String id = secondary ? d.second : d.first;
        if (id == null || id.isBlank()) { p.sendMessage(ChatColor.RED + "That ability slot is empty."); return; }
        String key = p.getUniqueId() + ":" + id;
        long now = System.currentTimeMillis(), ready = cooldowns.getOrDefault(key, 0L);
        if (ready > now) { p.sendMessage(ChatColor.GRAY + "Cooldown: " + ((ready-now+999)/1000) + "s"); return; }
        int cd = getConfig().getInt("settings.ability-cooldown-seconds", 35);
        cooldowns.put(key, now + cd * 1000L);
        switch (id) {
            case "momentum" -> { Vector v = p.getLocation().getDirection().multiply(1.7); v.setY(Math.max(0.35, v.getY()+0.25)); p.setVelocity(v); p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 24, .4, .2, .4, .03); p.playSound(p.getLocation(), Sound.ENTITY_BREEZE_JUMP, .8f, 1.2f); }
            case "fortune_touch" -> { p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.LUCK, 20*12, 1)); p.sendMessage(ChatColor.GREEN + "Fortune Touch activated."); }
            case "world_breaker" -> { p.getWorld().spawnParticle(Particle.EXPLOSION, p.getLocation(), 1); p.getWorld().spawnParticle(Particle.DUST, p.getLocation(), 90, 4, 1, 4, new Particle.DustOptions(Color.fromRGB(180, 70, 255), 1.8f)); p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, .7f); for (Player target : p.getWorld().getPlayers()) if (!target.equals(p) && target.getLocation().distanceSquared(p.getLocation()) <= 36) { target.setVelocity(target.getLocation().toVector().subtract(p.getLocation().toVector()).normalize().multiply(1.3).setY(.65)); target.damage(3.0, p); } }
            default -> p.sendMessage(ChatColor.RED + "This ability is not implemented yet.");
        }
        p.sendActionBar(ChatColor.LIGHT_PURPLE + id.replace('_',' ') + ChatColor.GRAY + " activated");
    }

    private ItemStack icon(String id) {
        Material mat = Material.PAPER;
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + id.replace('_',' ').toUpperCase(Locale.ROOT));
        meta.setLore(List.of(ChatColor.GRAY + "Power SMP ability", ChatColor.DARK_GRAY + "Category: " + category(id)));
        meta.setItemModel(new NamespacedKey(this, "ability_" + category(id)));
        meta.getPersistentDataContainer().set(abilityKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
    private String category(String id) {
        return switch (id) { case "momentum" -> "pvp"; case "fortune_touch" -> "grinding"; default -> "overpowered"; };
    }
    private void openMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_PURPLE + "Power SMP Abilities");
        PlayerLoadout d = data(p);
        inv.setItem(11, d.first == null ? new ItemStack(Material.BARRIER) : icon(d.first));
        inv.setItem(15, d.secondUnlocked && !d.second.isBlank() ? icon(d.second) : new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta m = info.getItemMeta(); m.setDisplayName(ChatColor.GOLD + "Your ability slots"); m.setLore(List.of(ChatColor.GRAY + "Slot 1: " + Objects.toString(d.first, "Empty"), ChatColor.GRAY + "Slot 2: " + (d.secondUnlocked ? Objects.toString(d.second, "Empty") : "Locked — craft an Ability Unlock Core"))); info.setItemMeta(m);
        inv.setItem(4, info); p.openInventory(inv);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("ability1") || name.equals("ability2")) {
            if (!(sender instanceof Player p)) return true;
            activate(p, name.equals("ability2")); return true;
        }
        if (name.equals("swap")) {
            if (!(sender instanceof Player p)) return true;
            PlayerLoadout d = data(p);
            if (!d.secondUnlocked || d.second.isBlank()) { p.sendMessage(ChatColor.RED + "You need to unlock and obtain a second ability first."); return true; }
            String tmp = d.first; d.first = d.second; d.second = tmp; save(p);
            p.sendMessage(ChatColor.GREEN + "Ability slots swapped."); return true;
        }
        if (!name.equals("powersmp")) return false;
        if (args.length == 0 || args[0].equalsIgnoreCase("abilities")) {
            if (sender instanceof Player p) openMenu(p); else sender.sendMessage("Abilities: " + String.join(", ", abilities));
            return true;
        }
        if (args[0].equalsIgnoreCase("reroll")) {
            if (args.length == 1 && sender instanceof Player p) { PlayerLoadout d=data(p); String next=pickAvailable(p.getUniqueId(), d.first); if(next==null){p.sendMessage(ChatColor.RED+"No unused ability is available.");return true;} d.first=next; save(p); p.sendMessage(ChatColor.GREEN+"Your first ability is now "+next+"."); return true; }
            if (!sender.hasPermission("powersmp.admin.reroll")) return true;
            if (args.length == 2 && args[1].equalsIgnoreCase("@a")) { for(Player p:Bukkit.getOnlinePlayers()) { PlayerLoadout d=data(p); String next=pickAvailable(p.getUniqueId(), d.first); if(next!=null){d.first=next;save(p);} } sender.sendMessage(ChatColor.GREEN+"Rerolled available online players."); return true; }
            if (args.length == 2) { Player p=Bukkit.getPlayerExact(args[1]); if(p==null){sender.sendMessage(ChatColor.RED+"Player is not online.");return true;} PlayerLoadout d=data(p); String next=pickAvailable(p.getUniqueId(), d.first); if(next==null){sender.sendMessage(ChatColor.RED+"No unused ability is available.");return true;} d.first=next;save(p);sender.sendMessage(ChatColor.GREEN+"Rerolled "+p.getName()+".");return true; }
        }
        if (args[0].equalsIgnoreCase("give") && args.length == 3 && sender.hasPermission("powersmp.admin")) {
            Player target=Bukkit.getPlayerExact(args[1]); String id=args[2].toLowerCase(Locale.ROOT);
            if(target==null || !abilities.contains(id)){sender.sendMessage(ChatColor.RED+"Usage: /powersmp give <online-player> <ability>");return true;}
            PlayerLoadout d=data(target); d.first=id; save(target); sender.sendMessage(ChatColor.GREEN+"Assigned "+id+" to "+target.getName()+".");return true;
        }
        if (args[0].equalsIgnoreCase("info") && args.length == 2) {
            Player target=Bukkit.getPlayerExact(args[1]); if(target==null){sender.sendMessage(ChatColor.RED+"Player is not online.");return true;}
            PlayerLoadout d=data(target); sender.sendMessage(target.getName()+": "+d.first+" / "+(d.second.isBlank()?"empty":d.second)); return true;
        }
        if (args[0].equalsIgnoreCase("reload") && sender.hasPermission("powersmp.admin")) { reloadConfig(); sender.sendMessage(ChatColor.GREEN+"Power SMP config reloaded."); return true; }
        if (args[0].equalsIgnoreCase("change")) { sender.sendMessage(ChatColor.YELLOW+"Ability recipes are configured in config.yml. Recipe editor GUI is planned for the next build."); return true; }
        sender.sendMessage(ChatColor.YELLOW+"Usage: /powersmp [abilities|reroll|give|info|change|reload]"); return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (c.getName().equalsIgnoreCase("powersmp") && args.length==1) return List.of("abilities","reroll","give","info","change","reload");
        if (c.getName().equalsIgnoreCase("powersmp") && args.length==2 && (args[0].equalsIgnoreCase("give")||args[0].equalsIgnoreCase("info")||args[0].equalsIgnoreCase("reroll"))) return new ArrayList<>(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList()) {{ add("@a"); }};
        if (c.getName().equalsIgnoreCase("powersmp") && args.length==3 && args[0].equalsIgnoreCase("give")) return abilities;
        return Collections.emptyList();
    }

    private static final class PlayerLoadout {
        String first, second; boolean secondUnlocked;
        PlayerLoadout(String first, String second, boolean secondUnlocked) { this.first=first; this.second=second==null?"":second; this.secondUnlocked=secondUnlocked; }
    }
}
