/**
           .-----------------. .----------------.  .----------------.  .----------------.  .----------------.
          | .--------------. || .--------------. || .--------------. || .--------------. || .--------------. |
          | | ____  _____  | || |     ____     | || | ____   ____  | || |     _____    | || |      __      | |
          | ||_   \|_   _| | || |   .'    `.   | || ||_  _| |_  _| | || |    |_   _|   | || |     /  \     | |
          | |  |   \ | |   | || |  /  .--.  \  | || |  \ \   / /   | || |      | |     | || |    / /\ \    | |
          | |  | |\ \| |   | || |  | |    | |  | || |   \ \ / /    | || |      | |     | || |   / ____ \   | |
          | | _| |_\   |_  | || |  \  `--'  /  | || |    \ ' /     | || |     _| |_    | || | _/ /    \ \_ | |
          | ||_____|\____| | || |   `.____.'   | || |     \_/      | || |    |_____|   | || ||____|  |____|| |
          | |              | || |              | || |              | || |              | || |              | |
          | '--------------' || '--------------' || '--------------' || '--------------' || '--------------' |
           '----------------'  '----------------'  '----------------'  '----------------'  '----------------'

    MIT License

    Copyright (c) 2025 Lumian Studio

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.
 */
package xyz.lumian.novia.api.platform;

import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.novia.api.platform.agnostic.PlatformInit;
import xyz.lumian.novia.api.platform.mod.IMutualEntrypoint;
import xyz.lumian.novia.api.platform.mod.InitContext;

import java.lang.reflect.Field;
import java.nio.file.Path;



//**********************************************************************************************************************
/// The platform handler acts as a bridge between multiple mod loaders (such as Fabric, Forge or NeoForge) and as such
/// allows unbiased access between the loaders similar functionality.
/// Examples of this is getting the environment that the mod is currently in, file paths inside the game directory or
/// specific work environment utilities.
///
/// This class does not, however, deal with the unification of the client and server relationship.
public interface IPlatform
    extends IMutualEntrypoint
{
    //******************************************************************************************************************
    IPlatform INSTANCE = null;
    
    /// A helper method to shut up the analysis of uninitialised fields.
    /// This should only be used in conjunction with [PlatformInit] and an existing implementation for it.
    static <T> T init() { throw new UnsupportedOperationException("unimplemented initialiser"); }
    
    //******************************************************************************************************************
    /// Must be called inside the platform implementation's [#initialise(InitContext)] method after initialisation.
    @ApiStatus.Internal
    default void finaliseInitialisation()
    {
    
    }
    
    //******************************************************************************************************************
    /// {@return the environment that the code is running in}
    Environment getEnvironment();
    
    /// {@return whether the code is currently run in a dev environment}
    boolean isInDev();
    
    /// {@return the game's root directory path (like '.minecraft')}
    Path getGameDir();
    
    /// {@return the game's config directory path (like '.minecraft/config')}
    Path getConfigDir();
    
    /// {@return the game's mod directory path (like '.minecraft/mods')}
    Path getModsDir();
    
    /// {@return a simple identifier for the current loader (e.g. Fabric > 'fabric'; NeoForge > 'neoforge')}
    String getLoaderName();
}
