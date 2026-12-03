package com.massivecraft.factions.item;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Memory-backed configured item catalog. Published definitions are immutable and every create call
 * returns a detached ItemStack.
 */
public final class ItemLibrary {

    private static volatile ItemLibrary instance;

    private final Logger logger;
    private final Set<String> warnedKeys = ConcurrentHashMap.newKeySet();

    private volatile Map<String, ItemDefinition> definitions = Collections.emptyMap();

    private ItemLibrary(FactionsPlugin owner) {
        this.logger = Objects.requireNonNull(owner, "owner").getLogger();
    }

    public static ItemLibrary getInstance() {
        ItemLibrary current = instance;

        if (current == null) {
            throw new IllegalStateException("ItemLibrary is not initialized or has already shut down.");
        }

        return current;
    }

    public static synchronized void initialize(FactionsPlugin owner) {
        if (instance != null) throw new IllegalStateException("ItemLibrary has already been initialized.");
        instance = new ItemLibrary(owner);
    }

    public static synchronized void shutdown() {
        instance = null;
    }

    /**
     * Creates a detached item from its cached configured template.
     */
    public ItemStack create(ItemKey key, Refactor... placeholders) {
        return create(key, null, placeholders);
    }

    /**
     * Creates a detached item using the supplied stack as its base while retaining configured
     * title, lore, amount, and placeholders.
     */
    public ItemStack create(ItemKey key, ItemStack base, Refactor... placeholders) {
        Objects.requireNonNull(key, "key");

        String path = requirePath(key);
        ItemDefinition definition = definitions.get(path);

        if (definition == null) {
            warnOnce(path, "No item definition is loaded for " + path + ". Using a barrier.");
            definition = ItemDefinition.missing();
        } else if (base == null && definition.requiresBase()) {
            warnOnce(path, "Item definition " + path + " requires a base ItemStack. Using a barrier.");
        }

        return definition.create(base, placeholders);
    }

    /**
     * Creates a detached item whose cached text is resolved by the supplied runtime formatter.
     */
    public ItemStack create(ItemKey key, UnaryOperator<String> formatter) {
        return create(key, null, formatter);
    }

    /**
     * Creates a detached item from a supplied base and resolves its cached text at runtime.
     */
    public ItemStack create(ItemKey key, ItemStack base, UnaryOperator<String> formatter) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(formatter, "formatter");

        String path = requirePath(key);
        ItemDefinition definition = definitions.get(path);

        if (definition == null) {
            warnOnce(path, "No item definition is loaded for " + path + ". Using a barrier.");
            definition = ItemDefinition.missing();
        } else if (base == null && definition.requiresBase()) {
            warnOnce(path, "Item definition " + path + " requires a base ItemStack. Using a barrier.");
        }

        return definition.create(base, formatter);
    }

    public boolean contains(ItemKey key) {
        Objects.requireNonNull(key, "key");
        return definitions.containsKey(requirePath(key));
    }

    public int size() {
        return definitions.size();
    }

    /**
     * Parses a one-off configured item for reload-time adapters that require its concrete value.
     */
    public static ItemStack createTransient(ConfigurationSection section) {
        return ItemDefinition.load(Objects.requireNonNull(section, "section"))
                .create(null, new Refactor[0]);
    }

    public synchronized boolean reload(ConfigurationSection root) {
        if (root == null) {
            logger.severe("Cannot reload ItemLibrary without a configuration root. Keeping the previous catalog.");
            return false;
        }

        Map<String, ItemDefinition> previous = definitions;
        Map<String, ItemDefinition> loaded = new HashMap<>();

        try {
            scan(root, "", loaded, previous);

            for (ItemIcons icon : ItemIcons.values()) {
                loadKnown(root, icon, loaded, previous);
            }
        } catch (RuntimeException failure) {
            logger.log(Level.SEVERE, "Unable to rebuild ItemLibrary. Keeping the previous catalog.", failure);
            return false;
        }

        definitions = Collections.unmodifiableMap(loaded);
        warnedKeys.clear();
        return true;
    }

    private void scan(ConfigurationSection parent, String parentPath,
                      Map<String, ItemDefinition> loaded,
                      Map<String, ItemDefinition> previous) {
        for (String key : parent.getKeys(false)) {
            if (!parent.isSet(key)) continue;

            ConfigurationSection child = parent.getConfigurationSection(key);
            if (child == null) continue;

            String path = parentPath.isEmpty() ? key : parentPath + '.' + key;
            if (isConfiguredItem(child)) load(path, child, loaded, previous);
            scan(child, path, loaded, previous);
        }
    }

    private void loadKnown(ConfigurationSection root, ItemKey key,
                           Map<String, ItemDefinition> loaded,
                           Map<String, ItemDefinition> previous) {
        String path = requirePath(key);
        if (loaded.containsKey(path)) return;

        ConfigurationSection section = root.isSet(path) ? root.getConfigurationSection(path) : null;
        if (section != null) {
            load(path, section, loaded, previous);
            return;
        }

        ItemDefinition oldDefinition = previous.get(path);
        if (oldDefinition != null) {
            loaded.put(path, oldDefinition);
            logger.warning("Item definition " + path + " is missing after reload. Keeping its previous value.");
            return;
        }

        loaded.put(path, ItemDefinition.missing());
        logger.warning("Item definition " + path + " is missing. Calls will receive a barrier.");
    }

    private void load(String path, ConfigurationSection section,
                      Map<String, ItemDefinition> loaded,
                      Map<String, ItemDefinition> previous) {
        try {
            loaded.put(path, ItemDefinition.load(section));
        } catch (RuntimeException failure) {
            ItemDefinition oldDefinition = previous.get(path);

            if (oldDefinition != null) {
                loaded.put(path, oldDefinition);
                logger.log(Level.WARNING,
                        "Unable to reload item definition " + path + ". Keeping its previous value.", failure);
                return;
            }

            loaded.put(path, ItemDefinition.missing());
            logger.log(Level.WARNING,
                    "Unable to load item definition " + path + ". Calls will receive a barrier.", failure);
        }
    }

    private boolean isConfiguredItem(ConfigurationSection section) {
        return section.contains("material")
                || section.contains("url")
                || (section.contains("title") && section.contains("lore"));
    }

    private String requirePath(ItemKey key) {
        String path = key.getPath();

        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Item key path cannot be empty.");
        }

        return path;
    }

    private void warnOnce(String path, String message) {
        if (warnedKeys.add(path)) logger.warning(message);
    }
}
