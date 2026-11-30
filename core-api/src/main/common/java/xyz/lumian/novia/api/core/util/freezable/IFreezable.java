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
package xyz.lumian.novia.api.core.util.freezable;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullUnmarked;

import java.io.Closeable;
import java.util.function.Consumer;
import java.util.function.Function;



//**********************************************************************************************************************
@NullUnmarked
public interface IFreezable<Self extends IFreezable<Self>>
{
    //******************************************************************************************************************
    record Scoped<T extends IFreezable<T>>(@NonNull T object)
        implements Closeable
    {
        //**************************************************************************************************************
        @Override
        public void close() { this.object.freeze(); }
    }
    
    //******************************************************************************************************************
    static <T extends IFreezable<T>> Scoped<T> using(final @NonNull T object) { return new Scoped<>(object); }
    
    //******************************************************************************************************************
    boolean isFrozen();
    
    //==================================================================================================================
    default void ifFrozen(final @NonNull Consumer<Self> consumer)
    {
        if (this.isFrozen())
        {
            //noinspection unchecked
            consumer.accept((Self) this);
        }
    }
    
    default void ifMutable(final @NonNull Consumer<Self> consumer)
    {
        if (!this.isFrozen())
        {
            //noinspection unchecked
            consumer.accept((Self) this);
        }
    }
    
    default <T> T mapSelf(final @NonNull Function<Self, T> ifMutable, final Function<Self, T> ifFrozen)
    {
        //noinspection unchecked
        return (this.isFrozen() ? ifFrozen : ifMutable).apply((Self) this);
    }
    
    //==================================================================================================================
    void freeze();
    
    //==================================================================================================================
    default void assertFrozen()
    {
        if (this.isFrozen())
        {
            throw new UnsupportedOperationException("object is already frozen");
        }
    }
}
