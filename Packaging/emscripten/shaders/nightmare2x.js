// Indexed frames come directly from SDL. No second animation loop or canvas readback.
(() => {
    const output = document.getElementById('webgpuNeuralCanvas');
    const button = document.getElementById('remasterToggleBtn');
    const rain = document.getElementById('rain-canvas');
    let gpu, pending, layoutKey, shown;
    window.nightmareWeather = false;

    function status(active) {
        const label = !window.currentWebGPURenderMode ? 'Original' : active ? 'HD 2x' : 'Ambiente';
        if (shown === label) return;
        shown = label;
        window.nightmareMode = label;
        if (button) button.textContent = label + ' - F2';
        output.style.opacity = active ? '1' : '0';
    }

    function fallback(error) {
        console.warn('[Nightmare] WebGPU desactivado', error);
        gpu = null;
        pending = null;
        status(false);
    }

    window.setWebGPURenderMode = () => {
        pending = null;
        window.nightmareWeather = false;
        status(false);
    };
    status(false);

    window.nightmareWorld = (ptr, pitch, w, h, bottom, biome, panels, lights) => {
        pending = null;
        if (!window.currentWebGPURenderMode || panels || document.hidden) return;
        const key = [w, h, bottom, innerWidth, innerHeight].join('/');
        if (layoutKey !== key) {
            layoutKey = key;
            const scale = Math.min(innerWidth / w, innerHeight / h);
            const left = Math.max(0, (innerWidth - w * scale) / 2);
            const top = Math.max(0, (innerHeight - h * scale) / 2);
            const bottomInset = Math.max(0, innerHeight - top - bottom * scale);
            const clip = 'inset(' + top + 'px ' + left + 'px ' + bottomInset + 'px ' + left + 'px)';
            output.style.clipPath = clip;
            if (rain) rain.style.clipPath = clip;
            const lightning = document.getElementById('lightning-overlay');
            if (lightning) lightning.style.clipPath = clip;
        }
        pending = { town: biome === 0, ready: false, w, h };
        if (!gpu || w * h > 2073600) return;
        try {
            gpu.world(ptr, pitch, w, h, lights);
            pending.ready = true;
        } catch (e) { fallback(e); }
    };

    window.nightmarePresent = (ptr, pitch, palette, virtualPad, w, h) => {
        const scene = pending;
        pending = null;
        window.nightmareWeather = !!scene?.town;
        if (!gpu || !scene?.ready || virtualPad || (w && (w !== scene.w || h !== scene.h))) return status(false);
        try {
            gpu.present(ptr, pitch, palette);
            status(true);
        } catch (e) { fallback(e); }
    };

    async function init() {
        if (!navigator.gpu) return;
        const adapter = await navigator.gpu.requestAdapter();
        if (!adapter) return;
        const device = await adapter.requestDevice();
        device.lost.then(fallback);
        device.addEventListener('uncapturederror', event => fallback(event.error));
        const context = output.getContext('webgpu');
        const format = navigator.gpu.getPreferredCanvasFormat();
        context.configure({ device, format });
        const response = await fetch('shaders/nightmare2x.wgsl?v=2');
        if (!response.ok) throw new Error('Shader HTTP ' + response.status);
        const module = device.createShaderModule({ code: await response.text() });
        const pipeline = await device.createRenderPipelineAsync({
            layout: 'auto',
            vertex: { module, entryPoint: 'vs' },
            fragment: { module, entryPoint: 'fs', targets: [{ format }] }
        });
        const usage = GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST;
        const emitters = device.createBuffer({ size: 128, usage: GPUBufferUsage.UNIFORM | GPUBufferUsage.COPY_DST });
        const empty = new Uint8Array(128);
        const colors = device.createTexture({ size: [256, 1], format: 'rgba8unorm', usage });
        let width, height, world, frame, group;
        function upload(texture, addr, stride) {
            device.queue.writeTexture({ texture }, Module.HEAPU8.subarray(addr, addr + stride * height), { bytesPerRow: stride }, [width, height]);
        }
        gpu = {
            world(ptr, pitch, w, h, lights) {
                if (w !== width || h !== height) {
                    world?.destroy();
                    frame?.destroy();
                    width = w;
                    height = h;
                    output.width = w * 2;
                    output.height = h * 2;
                    const desc = { size: [w, h], format: 'r8uint', usage };
                    world = device.createTexture(desc);
                    frame = device.createTexture(desc);
                    group = device.createBindGroup({
                        layout: pipeline.getBindGroupLayout(0),
                        entries: [world, frame, colors].map((texture, binding) =>
                            ({ binding, resource: texture.createView() })).concat({ binding: 3, resource: { buffer: emitters } })
                    });
                }
                upload(world, ptr, pitch);
                device.queue.writeBuffer(emitters, 0, lights ? Module.HEAPU8.subarray(lights, lights + 128) : empty);
            },
            present(ptr, pitch, palette) {
                upload(frame, ptr, pitch);
                device.queue.writeTexture({ texture: colors }, Module.HEAPU8.subarray(palette, palette + 1024), {}, [256, 1]);
                const encoder = device.createCommandEncoder();
                const pass = encoder.beginRenderPass({ colorAttachments: [{
                    view: context.getCurrentTexture().createView(), loadOp: 'clear', storeOp: 'store',
                    clearValue: [0, 0, 0, 1]
                }] });
                pass.setPipeline(pipeline);
                pass.setBindGroup(0, group);
                pass.draw(3);
                pass.end();
                device.queue.submit([encoder.finish()]);
            }
        };
    }
    init().catch(fallback);
})();
