#pragma once

#include <cstdint>

namespace gens_gl {

void Init();
void Destroy();
void Resize(int viewWidth, int viewHeight);
void RenderFrame(const uint16_t *rgb565, int srcWidth, int srcHeight, bool crtScanlines);

} // namespace gens_gl
