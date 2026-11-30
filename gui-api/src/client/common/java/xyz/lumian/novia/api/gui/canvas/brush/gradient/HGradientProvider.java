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
package xyz.lumian.novia.api.gui.canvas.brush.gradient;

import xyz.lumian.novia.api.gui.canvas.brush.VertexPalette;



//**********************************************************************************************************************
public record HGradientProvider(Gradient gradient, float step)
    implements IGradientProvider
{
    //******************************************************************************************************************
    @Override
    public VertexPalette getPalette(final float x1, final float y1, final float x2, final float y2)
    {
        final int start_colour = this.gradient.getColour(x1 * this.step);
        final int end_colour   = this.gradient.getColour(x2 * this.step);
        return new VertexPalette(start_colour, end_colour, start_colour, end_colour);
    }
    
    //==================================================================================================================
    @Override
    public void accept(final float x1, final float y1, final float x2, final float y2,
                       final VertexPalette.VertexConsumer consumer)
    {
        final int start_colour = this.gradient.getColour(x1 * this.step);
        final int end_colour   = this.gradient.getColour(x2 * this.step);
        consumer.accept(start_colour, end_colour, start_colour, end_colour);
    }

    @Override
    public void accept(final VertexPalette.VertexConsumer consumer)
    {
        final int start = this.gradient.startColour();
        final int end   = this.gradient.endColour();
        consumer.accept(start, end, start, end);
    }
}
