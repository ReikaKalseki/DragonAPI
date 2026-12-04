package Reika.DragonAPI.Base;

import java.io.InputStream;
import java.util.HashMap;

import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.model.ModelFormatException;
import net.minecraftforge.client.model.obj.GroupObject;
import net.minecraftforge.client.model.obj.WavefrontObject;

public abstract class ObjModelBase extends WavefrontObject {

	private final HashMap<String, GroupObject> groups = new HashMap();

	protected ObjModelBase(String name, InputStream in) throws ModelFormatException {
		super(name, in);

		for (GroupObject g : groupObjects) {
			groups.put(g.name, g);
		}
	}

	public final GroupObject getObject(String name) {
		return groups.get(name);
	}

	public final void draw(String name) {
		GroupObject g = this.getObject(name);
		if (g != null) {
			g.render();
		}
	}

	public final void draw(String name, int lighting, int color) {
		GroupObject g = this.getObject(name);
		if (g != null) {
			Tessellator v5 = Tessellator.instance;
			v5.startDrawing(g.glDrawingMode);
			v5.setBrightness(lighting);
			v5.setColorOpaque_I(color);
			g.render(Tessellator.instance);
			v5.draw();
		}
	}

	private GroupObject findGroupObject(String s) {
		for (GroupObject g : groupObjects) {
			if (g.name.equals(s))
				return g;
		}
		return null;
	}

}
