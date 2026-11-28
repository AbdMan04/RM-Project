package com.rms.factory;

import com.rms.model.Resource;
import com.rms.model.ResourceType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Looks up the concrete {@link ResourceFactory} for a resource type. Clients
 * never instantiate resource classes directly - they ask for the factory and
 * call {@code create(...)}.
 */
public final class ResourceFactoryProvider {

    private static final Map<ResourceType, ResourceFactory<? extends Resource>> FACTORIES =
            new EnumMap<>(ResourceType.class);

    static {
        register(new LaboratoryFactory());
        register(new ComputerWorkstationFactory());
        register(new ScientificEquipmentFactory());
        register(new MeetingRoomFactory());
    }

    private ResourceFactoryProvider() {
    }

    private static void register(ResourceFactory<? extends Resource> factory) {
        FACTORIES.put(factory.getResourceType(), factory);
    }

    public static ResourceFactory<? extends Resource> getFactory(ResourceType type) {
        ResourceFactory<? extends Resource> factory = FACTORIES.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("No factory registered for resource type " + type);
        }
        return factory;
    }

    public static Map<ResourceType, ResourceFactory<? extends Resource>> all() {
        return Collections.unmodifiableMap(FACTORIES);
    }
}
