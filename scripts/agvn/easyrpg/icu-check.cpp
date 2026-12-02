// AGVN Player - run on the build computer by icu.sh: with only the data file cut for libeasyrpg.so, ICU still opens
// every code page liblcf asks for (reader_util.cpp: CodepageToEncoding and DetectEncodings), converts with it, guesses
// a text's code page and has NFKC. Usage: icu-check <the cut icudt*.dat>
// Copyright (c) 2026 agvn.io - MIT License.
#include <cstdio>
#include <cstring>
#include <fstream>
#include <iterator>
#include <string>
#include <vector>
#include <unicode/ucnv.h>
#include <unicode/ucsdet.h>
#include <unicode/udata.h>
#include <unicode/unorm2.h>

static int failed = 0;

static void check(bool ok, const std::string& what) {
	if (!ok) {
		std::fprintf(stderr, "icu-check: %s\n", what.c_str());
		failed++;
	}
}

/** UTF-8 of {@code bytes} read as {@code encoding}; "?" when the converter does not open. */
static std::string decode(const char* encoding, const std::string& bytes) {
	UErrorCode status = U_ZERO_ERROR;
	char out[256];
	int32_t n = ucnv_convert("UTF-8", encoding, out, sizeof(out), bytes.data(), bytes.size(), &status);
	return U_SUCCESS(status) ? std::string(out, n) : "?";
}

int main(int argc, char** argv) {
	if (argc < 2) return 2;
	std::ifstream in(argv[1], std::ios::binary);
	static std::vector<char> data((std::istreambuf_iterator<char>(in)), std::istreambuf_iterator<char>());
	UErrorCode status = U_ZERO_ERROR;
	udata_setCommonData(data.data(), &status);
	check(U_SUCCESS(status) && !data.empty(), "the data file is not ICU's");

	// what liblcf opens for a game's code page, by the names it uses
	const char* names[] = {"ibm-943_P15A-2003", "windows-949-2000", "windows-936-2000", "windows-936", "windows-950",
		"windows-874", "windows-1250", "windows-1251", "windows-1252", "windows-1253", "windows-1254", "windows-1255",
		"windows-1256", "windows-1257", "windows-1258", "ibm-5348_P100-1997", "ibm-5346_P100-1998",
		"ibm-5347_P100-1998", "ibm-9448_X100-2005", "ibm-5349_P100-1998", "ibm-9447_P100-2002",
		// what its guess can name besides (it turns EUC-KR, GB18030 and ISO-8859-1 to -8 into the names above)
		"Shift_JIS", "EUC-JP", "Big5", "KOI8-R", "ISO-8859-9", "UTF-8", "UTF-16LE"};
	for (const char* name : names) {
		status = U_ZERO_ERROR;
		UConverter* c = ucnv_open(name, &status);
		check(U_SUCCESS(status) && c, std::string("no converter for ") + name);
		if (c) ucnv_close(c);
	}

	check(decode("ibm-943_P15A-2003", "\x83\x51\x81\x5b\x83\x80") == "ゲーム", "Japanese (932)");
	check(decode("ibm-943_P15A-2003", "C:\\Game") == "C:\\Game", "932 keeps the backslash");
	check(decode("windows-949-2000", "\xb0\xd4\xc0\xd3") == "게임", "Korean (949)");
	check(decode("windows-936-2000", "\xd3\xce\xcf\xb7") == "游戏", "Simplified Chinese (936)");
	check(decode("windows-950", "\xb9\x43\xc0\xb8") == "遊戲", "Traditional Chinese (950)");
	// 1258 writes a tone as a mark after its letter: e-circumflex (EA), dot below (F2)
	check(decode("windows-1258", "Vi\xea\xf2t") == "Vi\xc3\xaa\xcc\xa3t", "Vietnamese (1258)");
	check(decode("windows-1251", "\xc8\xe3\xf0\xe0") == "Игра", "Cyrillic (1251)");
	check(decode("windows-874", "\xe0\xa1\xc1") == "เกม", "Thai (874)");
	check(decode("windows-1252", "Caf\xe9 \x80") == "Café €", "Western (1252)");

	status = U_ZERO_ERROR;
	const UNormalizer2* nfkc = unorm2_getNFKCInstance(&status);
	check(U_SUCCESS(status) && nfkc, "no NFKC");
	if (nfkc) {
		const UChar wide[] = {0xFF21, 0xFF11, 0}; // fullwidth "A1"
		UChar plain[8];
		int32_t n = unorm2_normalize(nfkc, wide, 2, plain, 8, &status);
		check(U_SUCCESS(status) && n == 2 && plain[0] == 'A' && plain[1] == '1', "NFKC of fullwidth letters");
	}

	status = U_ZERO_ERROR;
	UCharsetDetector* detector = ucsdet_open(&status);
	const std::string japanese = "\x82\xb1\x82\xea\x82\xcd\x93\xfa\x96\x7b\x8c\xea\x82\xcc\x83\x65\x83\x4c\x83\x58\x83\x67"
		"\x82\xc5\x82\xb7\x81\x42\x83\x51\x81\x5b\x83\x80\x82\xf0\x8e\x6e\x82\xdf\x82\xdc\x82\xb7\x81\x42";
	ucsdet_setText(detector, japanese.data(), japanese.size(), &status);
	const UCharsetMatch* match = ucsdet_detect(detector, &status);
	const char* guess = U_SUCCESS(status) && match ? ucsdet_getName(match, &status) : "";
	check(std::strcmp(guess, "Shift_JIS") == 0, std::string("a Japanese text is guessed as ") + guess);
	ucsdet_close(detector);

	if (!failed) std::puts("icu-check: the cut data has what liblcf needs");
	return failed ? 1 : 0;
}
