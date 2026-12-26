#pragma once

#include "engine/surface.hpp"

#ifndef USE_SDL1
#ifdef USE_SDL3
#include <SDL3/SDL_render.h>
#else
#include <SDL.h>
#endif
#endif

namespace devilution {

/**
 * @brief Legacy software weather rendering (disabled in favor of hardware SDL2 / Web Weather Engine).
 */
inline void RenderWeatherRain(const Surface & /*out*/) { }
inline void ResetWeatherRain() { }
inline void RenderWeatherFog(const Surface & /*out*/) { }
inline void ResetWeatherFog() { }

/**
 * @brief Notify native hardware weather renderer of the current world viewport frame.
 * Called from DrawView() when rendering the live game world.
 */
void NotifyHardwareWeatherFrame(bool isTown, int clipLeft, int clipRight, int clipBottom);

#ifndef USE_SDL1
/**
 * @brief Render Diablo Rain 2.0 & Thunderstorm effects directly via hardware-accelerated SDL_Renderer
 * on native platforms (Android / Desktop). No-op on Emscripten (web uses #rain-canvas).
 */
void RenderHardwareWeather(SDL_Renderer *renderer, int screenWidth, int screenHeight);
#endif

} // namespace devilution
