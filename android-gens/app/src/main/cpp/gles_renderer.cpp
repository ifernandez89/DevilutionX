#include "gles_renderer.hpp"

#include <GLES2/gl2.h>
#include <android/log.h>
#include <algorithm>

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "GensGL", __VA_ARGS__)

namespace gens_gl {
namespace {

GLuint gProgram = 0;
GLuint gTexture = 0;
GLint gPosLoc = -1;
GLint gTexLoc = -1;
GLint gSamplerLoc = -1;
GLint gSrcHeightLoc = -1;
GLint gCrtEnabledLoc = -1;

int gViewW = 0;
int gViewH = 0;
int gTexW = 0;
int gTexH = 0;
bool gLastFilterLinear = false;

const char *kVertexShader = R"(
attribute vec2 aPos;
attribute vec2 aTexCoord;
varying vec2 vTexCoord;
void main() {
    gl_Position = vec4(aPos, 0.0, 1.0);
    vTexCoord = aTexCoord;
}
)";

const char *kFragmentShader = R"(
precision mediump float;
varying vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uSrcHeight;
uniform float uCrtEnabled;

void main() {
    vec3 color = texture2D(uTexture, vTexCoord).rgb;
    if (uCrtEnabled > 0.5) {
        // Authentic Sega Genesis CRT horizontal scanlines + subtle warmth & vignette
        float scan = sin(vTexCoord.y * uSrcHeight * 3.14159265 * 2.0);
        float mask = mix(0.76, 1.06, 0.5 + 0.5 * scan);
        color *= mask;

        // Subtle CRT edge vignette
        vec2 d = vTexCoord - vec2(0.5, 0.5);
        float vig = 1.0 - dot(d, d) * 0.28;
        color *= clamp(vig, 0.72, 1.0);
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
)";

GLuint CompileShader(GLenum type, const char *src)
{
	GLuint shader = glCreateShader(type);
	if (!shader)
		return 0;
	glShaderSource(shader, 1, &src, nullptr);
	glCompileShader(shader);
	GLint ok = 0;
	glGetShaderiv(shader, GL_COMPILE_STATUS, &ok);
	if (!ok) {
		char logBuf[512];
		glGetShaderInfoLog(shader, sizeof(logBuf), nullptr, logBuf);
		LOGE("Shader compile failed: %s", logBuf);
		glDeleteShader(shader);
		return 0;
	}
	return shader;
}

} // namespace

void Init()
{
	Destroy();

	GLuint vs = CompileShader(GL_VERTEX_SHADER, kVertexShader);
	GLuint fs = CompileShader(GL_FRAGMENT_SHADER, kFragmentShader);
	if (!vs || !fs) {
		if (vs) glDeleteShader(vs);
		if (fs) glDeleteShader(fs);
		return;
	}

	gProgram = glCreateProgram();
	glAttachShader(gProgram, vs);
	glAttachShader(gProgram, fs);
	glLinkProgram(gProgram);
	glDeleteShader(vs);
	glDeleteShader(fs);

	GLint linked = 0;
	glGetProgramiv(gProgram, GL_LINK_STATUS, &linked);
	if (!linked) {
		char logBuf[512];
		glGetProgramInfoLog(gProgram, sizeof(logBuf), nullptr, logBuf);
		LOGE("Program link failed: %s", logBuf);
		glDeleteProgram(gProgram);
		gProgram = 0;
		return;
	}

	gPosLoc = glGetAttribLocation(gProgram, "aPos");
	gTexLoc = glGetAttribLocation(gProgram, "aTexCoord");
	gSamplerLoc = glGetUniformLocation(gProgram, "uTexture");
	gSrcHeightLoc = glGetUniformLocation(gProgram, "uSrcHeight");
	gCrtEnabledLoc = glGetUniformLocation(gProgram, "uCrtEnabled");

	glGenTextures(1, &gTexture);
	glBindTexture(GL_TEXTURE_2D, gTexture);
	glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
	glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
	glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
	glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
	gLastFilterLinear = false;

	glDisable(GL_DEPTH_TEST);
	glDisable(GL_BLEND);
	glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
}

void Destroy()
{
	if (gTexture) {
		glDeleteTextures(1, &gTexture);
		gTexture = 0;
	}
	if (gProgram) {
		glDeleteProgram(gProgram);
		gProgram = 0;
	}
	gTexW = 0;
	gTexH = 0;
}

void Resize(int viewWidth, int viewHeight)
{
	gViewW = viewWidth;
	gViewH = viewHeight;
}

void RenderFrame(const uint16_t *rgb565, int srcWidth, int srcHeight, bool crtScanlines)
{
	glViewport(0, 0, gViewW, gViewH);
	glClear(GL_COLOR_BUFFER_BIT);

	if (!gProgram || !gTexture || !rgb565 || srcWidth <= 0 || srcHeight <= 0 || gViewW <= 0 || gViewH <= 0)
		return;

	glActiveTexture(GL_TEXTURE0);
	glBindTexture(GL_TEXTURE_2D, gTexture);
	glPixelStorei(GL_UNPACK_ALIGNMENT, 2);

	if (crtScanlines != gLastFilterLinear) {
		const GLint filter = crtScanlines ? GL_LINEAR : GL_NEAREST;
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
		gLastFilterLinear = crtScanlines;
	}

	if (srcWidth != gTexW || srcHeight != gTexH) {
		glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, srcWidth, srcHeight, 0, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, rgb565);
		gTexW = srcWidth;
		gTexH = srcHeight;
	} else {
		glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, srcWidth, srcHeight, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, rgb565);
	}

	// Preserve authentic 4:3 Sega Genesis aspect ratio centered in the display
	constexpr float targetAspect = 4.0f / 3.0f;
	const float viewAspect = static_cast<float>(gViewW) / static_cast<float>(gViewH);
	float sx = 1.0f;
	float sy = 1.0f;
	if (viewAspect > targetAspect) {
		sx = targetAspect / viewAspect;
	} else {
		sy = viewAspect / targetAspect;
	}

	const GLfloat vertices[] = {
		-sx, -sy, 0.0f, 1.0f,
		 sx, -sy, 1.0f, 1.0f,
		-sx,  sy, 0.0f, 0.0f,
		 sx,  sy, 1.0f, 0.0f,
	};

	glUseProgram(gProgram);
	glUniform1i(gSamplerLoc, 0);
	glUniform1f(gSrcHeightLoc, static_cast<float>(srcHeight));
	glUniform1f(gCrtEnabledLoc, crtScanlines ? 1.0f : 0.0f);

	glEnableVertexAttribArray(gPosLoc);
	glEnableVertexAttribArray(gTexLoc);
	glVertexAttribPointer(gPosLoc, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), vertices);
	glVertexAttribPointer(gTexLoc, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), vertices + 2);
	glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
	glDisableVertexAttribArray(gPosLoc);
	glDisableVertexAttribArray(gTexLoc);
}

} // namespace gens_gl
