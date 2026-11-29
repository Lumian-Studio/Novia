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
package xyz.lumian.novia.api.testmod;

import com.mojang.serialization.JsonOps;
import net.fabricmc.api.ModInitializer;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.ConfigManager;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.config.provider.SharedProvider;
import xyz.lumian.novia.api.config.registry.loader.IConfigLayout;
import xyz.lumian.novia.api.config.registry.loader.ProviderList;

import java.util.Objects;



//**********************************************************************************************************************
public class TestMod
    implements ModInitializer
{
    //******************************************************************************************************************
    public static final SharedProvider<WidgetTestConfig> TEST_CONFIG;
    
    // We create a temporary provider list, as we do have a client provider which we don't have in the main source set.
    //
    // We don't have to do this, as provider lists (and the config registry as well) will handle this distinction by
    // themselves internally.
    // However, if we don't want the client provider to linger around on the main source set, we will have to either
    // separate it the way we are doing it, or we individually register the provider solo or in a separate layout.
    @Nullable
    private static ProviderList PROVIDERS;
    
    //==================================================================================================================
    static
    {
        // We create our shared provider here so we can access it from anywhere
        TEST_CONFIG = SharedProvider.builder(WidgetTestConfig.SPEC)
            .build(WidgetTestConfig.ID);
        
        PROVIDERS = ProviderList.explicit()
            .addShared(TestMod.TEST_CONFIG);
    }
    
    //******************************************************************************************************************
    @ApiStatus.Internal
    public static void addClientProvider(final IConfigProvider<?> provider)
    {
        if (TestMod.PROVIDERS == null)
        {
            throw new IllegalStateException("providers have already been setup");
        }
        
        TestMod.PROVIDERS.addClient(provider);
    }
    
    //******************************************************************************************************************
    @Override
    public void onInitialize()
    {
        // Now we create our layout!
        //
        // Since it is a single provider we could as well just call registerProvider().
        // Make sure to do this in the initialiser, so our client and (possibly) server initialiser get their chance to
        // add their own providers (as needed).
        //
        Objects.requireNonNull(TestMod.PROVIDERS);
        ConfigManager.REGISTRY.registerLayout(TestMod.PROVIDERS, JsonOps.INSTANCE, new IConfigLayout.Individual());
        
        // We reset the list to finalise the layout's registration, as we won't need it any longer!
        TestMod.PROVIDERS = null;
    }
}
