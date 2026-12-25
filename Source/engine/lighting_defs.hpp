#pragma once

#include <cstddef>
#include <cstdint>

namespace devilution {

#define MAXLIGHTS 32
#define MAXVISION 4
#define NO_LIGHT -1

constexpr size_t NumLightRadiuses = 16;
extern uint8_t LightFalloffs[NumLightRadiuses][128];

constexpr char LightsMax = 15;

/** @brief A light table maps palette indices, so its size is the same as the palette size. */
constexpr size_t LightTableSize = 256;

/** @brief Number of supported light levels */
constexpr size_t NumLightingLevels = LightsMax + 1;

} // namespace devilution
