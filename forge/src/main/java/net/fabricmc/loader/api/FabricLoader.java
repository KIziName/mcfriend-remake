package net.fabricmc.loader.api;

import net.fabricmc.api.EnvType;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Minimal shim Implementing the small part of FabricLoader used by mcfriend.
 *
 * В настоящем Fabric Loader это интерфейс, поэтому и здесь интерфейс:
 * remapped-байткод зовёт getInstance() через InterfaceMethodref, и класс
 * на этом месте роняет верификатор (IncompatibleClassChangeError).
 */
public interface FabricLoader {
    FabricLoader INSTANCE = new Impl();

    static FabricLoader getInstance() {
        return INSTANCE;
    }

    Path getConfigDir();
    Path getGameDir();
    EnvType getEnvironmentType();
    boolean isDevelopmentEnvironment();
    Optional<ModContainer> getModContainer(String id);

    final class Impl implements FabricLoader {
        private static final ModContainer CONTAINER = ModContainer.of(() -> () -> "1.0.0");

        @Override
        public Path getConfigDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public Path getGameDir() {
            return FMLPaths.GAMEDIR.get();
        }

        @Override
        public EnvType getEnvironmentType() {
            return FMLEnvironment.dist.isClient() ? EnvType.CLIENT : EnvType.SERVER;
        }

        @Override
        public boolean isDevelopmentEnvironment() {
            return false;
        }

        @Override
        public Optional<ModContainer> getModContainer(String id) {
            return "mcfriend".equals(id) ? Optional.of(CONTAINER) : Optional.empty();
        }
    }
}
