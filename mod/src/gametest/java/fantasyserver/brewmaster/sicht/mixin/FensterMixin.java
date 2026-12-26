package fantasyserver.brewmaster.sicht.mixin;

import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Nur fuer die Sichtpruefung: Das Fenster wird versteckt angelegt, damit das Spiel im Hintergrund laeuft. Nicht im fertigen Mod. */
@Mixin(Window.class)
public abstract class FensterMixin
{
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwWindowHint(II)V", remap = false))
    private void brewmaster$versteckt(final int was, final int wert)
    {
        GLFW.glfwWindowHint(was, wert);
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
    }
}
