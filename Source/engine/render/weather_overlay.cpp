#include "engine/render/weather_overlay.hpp"

#if !defined(__EMSCRIPTEN__) && !defined(USE_SDL1)

#ifdef USE_SDL3
#include <SDL3/SDL_timer.h>
#endif

#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>

namespace devilution {
namespace {

constexpr float kPi = 3.14159265358979323846f;

// Fast deterministic PRNG (xorshift32) for zero-allocation weather particles
struct FastRng {
	uint32_t state = 0xD1AB1097u;

	uint32_t NextU32()
	{
		uint32_t x = state;
		x ^= x << 13;
		x ^= x >> 17;
		x ^= x << 5;
		state = x;
		return x;
	}

	float NextFloat()
	{
		return static_cast<float>(NextU32() & 0x00FFFFFFu) / static_cast<float>(0x01000000u);
	}

	int NextInt(int bound)
	{
		return bound > 0 ? static_cast<int>(NextU32() % static_cast<uint32_t>(bound)) : 0;
	}
};

struct LightZone {
	float x;
	float y;
	float radius;
	uint8_t r;
	uint8_t g;
	uint8_t b;
};

constexpr std::array<LightZone, 3> kLightZones = {{
	{ 0.50f, 0.48f, 0.26f, 255, 175, 75 }, // Town bonfire
	{ 0.21f, 0.33f, 0.20f, 255, 190, 80 }, // Griswold's forge glow
	{ 0.77f, 0.33f, 0.18f, 245, 170, 70 }, // Tavern / east windows
}};

struct RainDrop {
	float x = 0.0f;
	float y = 0.0f;
	float speedY = 14.0f;
	float length = 6.0f;
	float alpha = 0.4f;
	float floorY = 300.0f;
	int layer = 0;     // 0: Far, 1: Mid, 2: Near
	int morphType = 0; // 0: dot, 1: short, 2: medium, 3: double streak
	float life = 9999.0f;
};

struct Splash {
	float x = 0.0f;
	float y = 0.0f;
	float life = 0.0f;
	float maxLife = 4.0f;
	float size = 2.5f;
	bool active = false;
};

struct Ember {
	float x = 0.0f;
	float y = 0.0f;
	float speedX = 0.0f;
	float speedY = -0.5f;
	float size = 1.5f;
	float life = 80.0f;
	float maxLife = 160.0f;
	uint8_t g = 190;
};

struct PuddleGlint {
	float x = 0.0f;
	float y = 0.0f;
	float maxAlpha = 0.22f;
	float life = 20.0f;
	float maxLife = 30.0f;
	uint8_t r = 255;
	uint8_t g = 180;
	uint8_t b = 75;
};

constexpr int kFarCount = 85;
constexpr int kMidCount = 135;
constexpr int kNearCount = 16;
constexpr int kTotalDrops = kFarCount + kMidCount + kNearCount;
constexpr int kMaxSplashes = 32;
constexpr int kEmberCount = 20;
constexpr int kPuddleCount = 10;

struct HardwareWeatherState {
	bool frameActive = false;
	uint32_t lastNotifyMs = 0;
	int clipLeft = 0;
	int clipRight = 0;
	int clipBottom = 0;

	bool initialized = false;
	int cachedW = 0;
	int cachedH = 0;
	uint32_t lastRenderMs = 0;

	float simTime = 0.0f;
	float weatherIntensity = 0.65f;
	float currentGust = 0.0f;
	float targetGust = 0.0f;
	float nextGustTime = 8.0f;

	// Double-flash thunderstorm lightning state machine
	float nextLightningTimer = 5.5f;
	float lightningPhaseTimer = 0.0f;
	float lightningPeakAlpha = 0.0f;
	float lightningCurrentAlpha = 0.0f;
	int lightningStage = 0; // 0: idle, 1: primary flash, 2: dark gap, 3: secondary flash
	bool lightningHasSecondFlash = false;

	FastRng rng;
	std::array<RainDrop, kTotalDrops> drops;
	std::array<Splash, kMaxSplashes> splashes;
	std::array<Ember, kEmberCount> embers;
	std::array<PuddleGlint, kPuddleCount> glints;

	void ResetDrop(RainDrop &d, int width, int height, float scale, bool initial)
	{
		const float fw = static_cast<float>(width);
		const float fh = static_cast<float>(height);
		d.x = rng.NextFloat() * (fw + 220.0f * scale) - 50.0f * scale;
		d.y = initial ? rng.NextFloat() * (fh * 0.90f) : -20.0f * scale;
		d.life = (d.layer == 2) ? static_cast<float>(3 + rng.NextInt(5)) : 9999.0f;

		if (d.layer == 0) {
			d.speedY = (11.5f + rng.NextFloat() * 3.0f) * scale;
			d.length = (3.8f + rng.NextFloat() * 2.8f) * scale;
			d.alpha = 0.25f + rng.NextFloat() * 0.14f;
		} else if (d.layer == 1) {
			d.speedY = (15.5f + rng.NextFloat() * 4.5f) * scale;
			const float baseLen = (d.morphType == 0) ? 3.5f : (d.morphType == 1) ? 6.0f : (d.morphType == 2) ? 8.8f : 11.0f;
			d.length = baseLen * scale;
			d.alpha = 0.42f + rng.NextFloat() * 0.22f;
		} else {
			d.speedY = (21.5f + rng.NextFloat() * 5.5f) * scale;
			d.length = (14.0f + rng.NextFloat() * 7.0f) * scale;
			d.alpha = 0.66f + rng.NextFloat() * 0.20f;
		}

		const float minFloor = fh * 0.56f;
		const float maxFloor = fh * 0.72f;
		d.floorY = minFloor + rng.NextFloat() * (maxFloor - minFloor);
	}

	void SpawnSplash(float x, float y, int layer, float scale)
	{
		for (auto &s : splashes) {
			if (!s.active) {
				s.x = x;
				s.y = y;
				s.life = 4.0f;
				s.maxLife = 4.0f;
				s.size = ((layer == 0) ? 1.5f : (layer == 1) ? 2.5f : 3.6f) * scale;
				s.active = true;
				return;
			}
		}
	}

	void ResetEmber(Ember &e, int width, int height, float scale, bool initial)
	{
		const float fw = static_cast<float>(width);
		const float fh = static_cast<float>(height);
		e.x = fw * 0.22f + rng.NextFloat() * (fw * 0.56f);
		e.y = initial ? (fh * 0.40f + rng.NextFloat() * (fh * 0.42f))
		              : (fh * 0.55f + rng.NextFloat() * (fh * 0.28f));
		e.size = std::max(1.0f, (1.0f + rng.NextFloat() * 1.6f) * scale);
		e.speedY = -(0.35f + rng.NextFloat() * 0.70f) * scale;
		e.speedX = (rng.NextFloat() - 0.5f) * 0.55f * scale;
		e.maxLife = 160.0f;
		e.life = static_cast<float>(40 + rng.NextInt(120));
		e.g = static_cast<uint8_t>(165 + rng.NextInt(65));
	}

	void ResetGlint(PuddleGlint &g, int width, int height)
	{
		const LightZone &src = kLightZones[static_cast<size_t>(rng.NextInt(static_cast<int>(kLightZones.size())))];
		const float angle = rng.NextFloat() * (2.0f * kPi);
		const float rad = rng.NextFloat() * src.radius * 0.85f;
		g.x = (src.x + std::cos(angle) * rad) * static_cast<float>(width);
		g.y = (src.y + std::sin(angle) * rad * 0.5f) * static_cast<float>(height);
		g.maxAlpha = 0.12f + rng.NextFloat() * 0.26f;
		g.maxLife = static_cast<float>(15 + rng.NextInt(30));
		g.life = g.maxLife;
		g.r = src.r;
		g.g = src.g;
		g.b = src.b;
	}

	void Init(int width, int height)
	{
		cachedW = width;
		cachedH = height;
		const float scale = std::max(0.5f, static_cast<float>(height) / 480.0f);

		int idx = 0;
		for (int i = 0; i < kFarCount; ++i, ++idx) {
			drops[idx].layer = 0;
			drops[idx].morphType = rng.NextInt(4);
			ResetDrop(drops[idx], width, height, scale, true);
		}
		for (int i = 0; i < kMidCount; ++i, ++idx) {
			drops[idx].layer = 1;
			drops[idx].morphType = rng.NextInt(4);
			ResetDrop(drops[idx], width, height, scale, true);
		}
		for (int i = 0; i < kNearCount; ++i, ++idx) {
			drops[idx].layer = 2;
			drops[idx].morphType = rng.NextInt(4);
			ResetDrop(drops[idx], width, height, scale, true);
		}
		for (auto &s : splashes) {
			s.active = false;
		}
		for (auto &e : embers) {
			ResetEmber(e, width, height, scale, true);
		}
		for (auto &g : glints) {
			ResetGlint(g, width, height);
		}

		initialized = true;
	}

	void UpdateLightning(float dtSec)
	{
		if (lightningStage == 0) {
			lightningCurrentAlpha = 0.0f;
			nextLightningTimer -= dtSec;
			if (nextLightningTimer <= 0.0f) {
				lightningPeakAlpha = 0.22f + rng.NextFloat() * 0.24f;
				lightningCurrentAlpha = lightningPeakAlpha;
				lightningStage = 1;
				lightningPhaseTimer = 0.080f;
				lightningHasSecondFlash = (rng.NextFloat() > 0.40f);
			}
		} else {
			lightningPhaseTimer -= dtSec;
			if (lightningPhaseTimer <= 0.0f) {
				if (lightningStage == 1) {
					lightningCurrentAlpha = 0.0f;
					if (lightningHasSecondFlash) {
						lightningStage = 2;
						lightningPhaseTimer = 0.070f;
					} else {
						lightningStage = 0;
						nextLightningTimer = 7.0f + rng.NextFloat() * 12.0f;
					}
				} else if (lightningStage == 2) {
					lightningStage = 3;
					lightningCurrentAlpha = lightningPeakAlpha * 0.65f;
					lightningPhaseTimer = 0.055f;
				} else {
					lightningStage = 0;
					lightningCurrentAlpha = 0.0f;
					nextLightningTimer = 7.0f + rng.NextFloat() * 12.0f;
				}
			}
		}
	}
};

HardwareWeatherState gWeather;

inline void DrawLineF(SDL_Renderer *renderer, float x1, float y1, float x2, float y2)
{
#ifdef USE_SDL3
	SDL_RenderLine(renderer, x1, y1, x2, y2);
#else
	SDL_RenderDrawLineF(renderer, x1, y1, x2, y2);
#endif
}

inline void FillRectF(SDL_Renderer *renderer, float x, float y, float w, float h)
{
	SDL_FRect rect { x, y, w, h };
#ifdef USE_SDL3
	SDL_RenderFillRect(renderer, &rect);
#else
	SDL_RenderFillRectF(renderer, &rect);
#endif
}

} // namespace

void NotifyHardwareWeatherFrame(bool isTown, int clipLeft, int clipRight, int clipBottom)
{
	gWeather.frameActive = isTown;
	gWeather.clipLeft = clipLeft;
	gWeather.clipRight = clipRight;
	gWeather.clipBottom = clipBottom;
	gWeather.lastNotifyMs = SDL_GetTicks();
}

void RenderHardwareWeather(SDL_Renderer *renderer, int screenWidth, int screenHeight)
{
	if (renderer == nullptr || screenWidth <= 0 || screenHeight <= 0)
		return;

	const uint32_t nowMs = SDL_GetTicks();
	// Automatically deactivate when DrawView hasn't run recently (menus, loading screens, cinematics)
	if (!gWeather.frameActive || (nowMs - gWeather.lastNotifyMs) > 250u) {
		gWeather.lastRenderMs = nowMs;
		return;
	}

	const int clipLeft = std::clamp(gWeather.clipLeft, 0, screenWidth);
	const int clipRight = std::clamp(gWeather.clipRight, 0, screenWidth);
	const int clipBottom = std::clamp(gWeather.clipBottom, 0, screenHeight);
	if (clipRight <= clipLeft || clipBottom <= 0) {
		gWeather.lastRenderMs = nowMs;
		return;
	}

	if (!gWeather.initialized || gWeather.cachedW != screenWidth || gWeather.cachedH != screenHeight) {
		gWeather.Init(screenWidth, screenHeight);
		gWeather.lastRenderMs = nowMs;
	}

	float dtSec = 0.016f;
	if (gWeather.lastRenderMs != 0 && nowMs > gWeather.lastRenderMs) {
		dtSec = static_cast<float>(nowMs - gWeather.lastRenderMs) / 1000.0f;
		dtSec = std::clamp(dtSec, 0.001f, 0.05f);
	}
	gWeather.lastRenderMs = nowMs;

	const float dt60 = dtSec * 60.0f;
	const float scale = std::max(0.5f, static_cast<float>(screenHeight) / 480.0f);
	const float invW = 1.0f / static_cast<float>(screenWidth);
	const float invH = 1.0f / static_cast<float>(screenHeight);

	gWeather.simTime += dtSec;
	if (gWeather.simTime > gWeather.nextGustTime) {
		gWeather.targetGust = (gWeather.rng.NextFloat() - 0.5f) * 2.2f;
		gWeather.nextGustTime = gWeather.simTime + 9.0f + gWeather.rng.NextFloat() * 8.0f;
	}
	gWeather.currentGust += (gWeather.targetGust - gWeather.currentGust) * std::min(1.0f, 0.04f * dt60);
	const float activeWindX = (-2.3f + std::sin(gWeather.simTime * 0.4f) * 0.45f + gWeather.currentGust) * scale;
	gWeather.weatherIntensity = 0.65f + std::sin(gWeather.simTime * 0.04f) * 0.25f;
	gWeather.UpdateLightning(dtSec);

	// Clip strictly to visible Tristram playfield (above bottom HUD and excluding open side panels)
	const SDL_Rect clipRect { clipLeft, 0, clipRight - clipLeft, clipBottom };
	SDL_SetRenderDrawBlendMode(renderer, SDL_BLENDMODE_BLEND);
#ifdef USE_SDL3
	SDL_SetRenderClipRect(renderer, &clipRect);
#else
	SDL_RenderSetClipRect(renderer, &clipRect);
#endif

	// 1. Floating Hot Embers / Fireflies (Ascuas Volantes)
	for (auto &emb : gWeather.embers) {
		emb.y += emb.speedY * dt60;
		emb.x += (emb.speedX + activeWindX * 0.12f) * dt60;
		emb.life -= dt60;
		if (emb.life <= 0.0f || emb.y < static_cast<float>(screenHeight) * 0.22f) {
			gWeather.ResetEmber(emb, screenWidth, screenHeight, scale, false);
		}
		const float progress = std::clamp(emb.life / emb.maxLife, 0.0f, 1.0f);
		const float embAlpha = std::sin(progress * kPi) * 0.80f;
		if (embAlpha > 0.02f) {
			const uint8_t a = static_cast<uint8_t>(std::clamp(embAlpha * 255.0f, 0.0f, 255.0f));
			SDL_SetRenderDrawColor(renderer, 255, emb.g, 40, a);
			FillRectF(renderer, emb.x, emb.y, emb.size, emb.size);
		}
	}

	// 2. Wet Mud Reflections & Puddle Glints
	for (auto &glint : gWeather.glints) {
		glint.life -= dt60;
		if (glint.life <= 0.0f) {
			gWeather.ResetGlint(glint, screenWidth, screenHeight);
		}
		const float progress = 1.0f - std::clamp(glint.life / glint.maxLife, 0.0f, 1.0f);
		const float alpha = std::sin(progress * kPi) * glint.maxAlpha;
		if (alpha > 0.02f && glint.y < static_cast<float>(clipBottom - 2)) {
			const uint8_t a = static_cast<uint8_t>(std::clamp(alpha * 255.0f, 0.0f, 255.0f));
			SDL_SetRenderDrawColor(renderer, glint.r, glint.g, glint.b, a);
			FillRectF(renderer, glint.x, glint.y, 2.0f * scale, std::max(1.0f, scale));
		}
	}

	// 3. Rain Drops across 3 Depth Layers (Far / Mid / Near)
	const int activeDropCount = std::clamp(
	    static_cast<int>(static_cast<float>(kTotalDrops) * (gWeather.weatherIntensity / 0.65f)),
	    0, kTotalDrops);
	const float intensityScale = gWeather.weatherIntensity / 0.65f;
	const float maxLimit = static_cast<float>(clipBottom) - 2.0f;

	for (int i = 0; i < activeDropCount; ++i) {
		auto &d = gWeather.drops[static_cast<size_t>(i)];
		const float layerWindFactor = (d.layer == 0) ? 0.75f : (d.layer == 1) ? 1.0f : 1.35f;
		d.x += activeWindX * layerWindFactor * dt60;
		d.y += d.speedY * dt60;

		if (d.layer == 2) {
			d.life -= dt60;
			if (d.life <= 0.0f) {
				gWeather.ResetDrop(d, screenWidth, screenHeight, scale, false);
				continue;
			}
		}

		if (d.y >= d.floorY || d.y > maxLimit) {
			if (d.y <= maxLimit && gWeather.rng.NextFloat() > 0.45f) {
				gWeather.SpawnSplash(d.x, d.y, d.layer, scale);
			}
			gWeather.ResetDrop(d, screenWidth, screenHeight, scale, false);
			continue;
		}

		if (d.x < static_cast<float>(clipLeft - 24) || d.x > static_cast<float>(clipRight + 24))
			continue;

		// Dynamic local warm tint near bonfire / forge / tavern light zones
		const float normX = d.x * invW;
		const float normY = d.y * invH;
		float r = 195.0f;
		float g = 215.0f;
		float b = 245.0f;
		float boost = 1.0f;

		for (const auto &src : kLightZones) {
			const float dx = normX - src.x;
			const float dy = normY - src.y;
			const float distSq = dx * dx + dy * dy;
			const float radSq = src.radius * src.radius;
			if (distSq < radSq) {
				const float factor = 1.0f - std::sqrt(distSq) / src.radius;
				r = r * (1.0f - factor) + static_cast<float>(src.r) * factor;
				g = g * (1.0f - factor) + static_cast<float>(src.g) * factor;
				b = b * (1.0f - factor) + static_cast<float>(src.b) * factor;
				boost += factor * 0.6f;
				break;
			}
		}

		const float finalAlpha = std::min(1.0f, d.alpha * boost * intensityScale);
		const uint8_t cr = static_cast<uint8_t>(std::clamp(r, 0.0f, 255.0f));
		const uint8_t cg = static_cast<uint8_t>(std::clamp(g, 0.0f, 255.0f));
		const uint8_t cb = static_cast<uint8_t>(std::clamp(b, 0.0f, 255.0f));
		const uint8_t ca = static_cast<uint8_t>(std::clamp(finalAlpha * 255.0f, 0.0f, 255.0f));

		SDL_SetRenderDrawColor(renderer, cr, cg, cb, ca);
		const float x2 = d.x + activeWindX * 1.8f;
		const float y2 = d.y + d.length;
		DrawLineF(renderer, d.x, d.y, x2, y2);

		if (d.layer == 2) {
			// Slightly thicker streak for close camera-lens rain
			DrawLineF(renderer, d.x + 1.0f, d.y, x2 + 1.0f, y2);
		} else if (d.morphType == 3 && d.layer == 1) {
			// Double streak morphology
			DrawLineF(renderer, d.x + 3.0f * scale, d.y - 2.0f * scale,
			    d.x + 3.0f * scale + activeWindX * 1.8f, d.y - 2.0f * scale + d.length * 0.75f);
		}
	}

	// 4. Ground Impact Splashes (isometric flattened diamond ripple + micro-droplets)
	for (auto &sp : gWeather.splashes) {
		if (!sp.active)
			continue;
		sp.life -= dt60;
		if (sp.life <= 0.0f) {
			sp.active = false;
			continue;
		}
		const float alpha = (sp.life / sp.maxLife) * 0.45f;
		const uint8_t a = static_cast<uint8_t>(std::clamp(alpha * 255.0f, 0.0f, 255.0f));
		const float rx = sp.size * 1.8f;
		const float ry = sp.size * 0.85f;
		SDL_SetRenderDrawColor(renderer, 180, 195, 210, a);
		DrawLineF(renderer, sp.x - rx, sp.y, sp.x, sp.y - ry);
		DrawLineF(renderer, sp.x, sp.y - ry, sp.x + rx, sp.y);
		DrawLineF(renderer, sp.x + rx, sp.y, sp.x, sp.y + ry);
		DrawLineF(renderer, sp.x, sp.y + ry, sp.x - rx, sp.y);
		FillRectF(renderer, sp.x - 2.0f * scale, sp.y - 1.0f * scale, 1.0f, 1.0f);
		FillRectF(renderer, sp.x + 2.0f * scale, sp.y - 1.0f * scale, 1.0f, 1.0f);
	}

	// 5. Double-Flash Thunderstorm Lightning Overlay
	if (gWeather.lightningCurrentAlpha > 0.01f) {
		const uint8_t la = static_cast<uint8_t>(std::clamp(gWeather.lightningCurrentAlpha * 255.0f, 0.0f, 255.0f));
		SDL_SetRenderDrawColor(renderer, 215, 230, 255, la);
		FillRectF(renderer, static_cast<float>(clipLeft), 0.0f,
		    static_cast<float>(clipRight - clipLeft), static_cast<float>(clipBottom));
	}

	// Restore SDL renderer clip rect & blend mode for virtual gamepad / subsequent draws
#ifdef USE_SDL3
	SDL_SetRenderClipRect(renderer, nullptr);
#else
	SDL_RenderSetClipRect(renderer, nullptr);
#endif
	SDL_SetRenderDrawBlendMode(renderer, SDL_BLENDMODE_NONE);
}

} // namespace devilution

#else

namespace devilution {

void NotifyHardwareWeatherFrame(bool /*isTown*/, int /*clipLeft*/, int /*clipRight*/, int /*clipBottom*/) { }

#ifndef USE_SDL1
void RenderHardwareWeather(SDL_Renderer * /*renderer*/, int /*screenWidth*/, int /*screenHeight*/) { }
#endif

} // namespace devilution

#endif
