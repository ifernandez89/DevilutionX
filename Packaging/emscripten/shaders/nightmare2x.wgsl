// Scale2x edge rules on palette indices, with a partial blend to keep fine outlines.
@group(0) @binding(0) var world: texture_2d<u32>;
@group(0) @binding(1) var frame: texture_2d<u32>;
@group(0) @binding(2) var palette: texture_2d<f32>;

@group(0) @binding(3) var<uniform> lights: array<vec4f, 8>;

fn spellGlow(pixel: vec2f) -> vec3f {
    var sum = vec3f(0.0);
    for (var i = 0u; i < 8u; i++) {
        let light = lights[i];
        if (light.z <= 0.0) { break; }
        let offset = (pixel - light.xy) * vec2f(1.0, 1.4) / light.z;
        let falloff = max(0.0, 1.0 - dot(offset, offset));
        var tint = vec3f(1.0, 0.28, 0.065);
        switch u32(light.w) {
            case 1u: { tint = vec3f(0.22, 0.50, 1.0); }
            case 2u: { tint = vec3f(0.33, 1.0, 0.10); }
            case 3u: { tint = vec3f(1.0, 0.86, 0.46); }
            default: {}
        }
        sum += tint * falloff * falloff;
    }
    return min(sum, vec3f(1.4));
}

@vertex fn vs(@builtin(vertex_index) i: u32) -> @builtin(position) vec4f {
    return vec4f(f32((i << 1u) & 2u) * 2.0 - 1.0, f32(i & 2u) * 2.0 - 1.0, 0.0, 1.0);
}

fn rgb(index: u32) -> vec3f {
    return textureLoad(palette, vec2i(i32(index), 0), 0).rgb;
}

fn sampleWorld(p: vec2i) -> u32 {
    let last = vec2i(textureDimensions(world)) - vec2i(1);
    return textureLoad(world, clamp(p, vec2i(0), last), 0).r;
}

@fragment fn fs(@builtin(position) pos: vec4f) -> @location(0) vec4f {
    let sub = vec2i(pos.xy);
    let p = sub / 2;
    let center = sampleWorld(p);
    let finalIndex = textureLoad(frame, p, 0).r;
    if (center != finalIndex || center == 0u) {
        return vec4f(rgb(finalIndex), 1.0);
    }
    let side = (sub % 2) * 2 - vec2i(1);
    let dx = vec2i(side.x, 0);
    let dy = vec2i(0, side.y);
    let a = sampleWorld(p + dx);
    let b = sampleWorld(p + dy);
    let c = sampleWorld(p - dx);
    let d = sampleWorld(p - dy);
    var color = rgb(center);
    if (a == b && a != c && b != d) {
        color = mix(color, rgb(a), 0.72);
    }

    // Preserve the engine's shadow mask. Only visible bright neighbors scatter color.
    let neighbors = max(max(rgb(a), rgb(b)), max(rgb(c), rgb(d)));
    let luma = dot(color, vec3f(0.299, 0.587, 0.114));
    let tint = mix(vec3f(0.98, 1.02, 1.10), vec3f(1.08, 1.03, 0.98), smoothstep(0.10, 0.56, luma));
    let glow = max(neighbors - vec3f(0.65), vec3f(0.0)) * smoothstep(0.015, 0.14, luma);
    return vec4f(mix(vec3f(luma), color, 1.08) * tint
        + 0.17 * glow + spellGlow(pos.xy * 0.5) * min(0.20, luma * 0.85), 1.0);
}
