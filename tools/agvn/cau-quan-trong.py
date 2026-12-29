#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""The 100 sentences a wrong translation of which costs a player his game or his saves, as sheets for native readers.

    python tools/agvn/cau-quan-trong.py            writes docs/agvn/cau-quan-trong/<language>.csv anew
    python tools/agvn/cau-quan-trong.py <folder>   ... into another folder

One sheet a language (en, th, in, tl, zh-rCN): the English text (for the English sheet the Vietnamese one), what the
app says now, and an empty column for a better sentence. Run it again before sending a sheet: the texts change with the
app, and what a reader wrote into an old one is overwritten here. A name the app no longer has is said and left out.
"""
import csv
import os
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, "app", "src", "main", "res")
SHEETS = os.path.join(ROOT, "docs", "agvn", "cau-quan-trong")
LANGS = {"en": "English", "th": "Thai", "in": "Indonesian", "tl": "Filipino", "zh-rCN": "Simplified Chinese"}
# What the sentence is about, and the names of the strings
GROUPS = {
    "Deleting a game, its environment or files": """
        agvn_ui_library_remove_many_question do_you_want_to_remove_this_shortcut agvn_nc_lib_env_games
        agvn_nc_lib_env_saves agvn_nc_lib_env_move agvn_nc_lib_env_kept agvn_nc_lib_env_not_kept
        agvn_nc_lib_env_last agvn_nc_lib_env_failed agvn_ui_app_env_remove_message
        do_you_want_to_remove_this_container agvn_ui_app_env_remove_title agvn_ui_app_fm_delete_confirm
        agvn_unpack_delete_message agvn_unpack_delete_message_set agvn_unpack_delete_title agvn_unpack_delete_yes
        agvn_unpack_delete_failed agvn_nc_fm_merge_message agvn_nc_fm_drive_z_refused agvn_nc_set_delete_ask
        agvn_nc_set_in_use agvn_light_reset_ask agvn_nc_log_delete_question agvn_nc_passwords_forget
        agvn_ui_app_onb_remove_driver_message agvn_ui_app_onb_remove_component_message
        agvn_ui_app_onb_remove_bundled_proton_message do_you_want_to_remove_this_content
        do_you_want_to_remove_this_wine_version do_you_want_to_remove_this_profile
        agvn_ui_library_remove_from_library""",
    "Restoring or replacing saves": """
        agvn_nc_luu_restore_title agvn_nc_luu_restore_ask agvn_nc_luu_restore_back agvn_nc_luu_restore_older
        agvn_nc_luu_unsure agvn_nc_luu_unsure_folder agvn_nc_luu_restore_kept agvn_nc_luu_restore_none
        agvn_nc_luu_same agvn_nc_luu_undo agvn_nc_luu_undo_title agvn_nc_luu_undo_ask agvn_nc_luu_undo_older
        agvn_nc_luu_unchanged agvn_ui_library_restore agvn_ui_library_restored agvn_ui_library_restore_failed
        agvn_nc_luu_moved_kept""",
    "Bringing saves in, taking them out, backing them up": """
        agvn_save_import_where agvn_save_import_unknown agvn_save_import_none agvn_save_imported
        agvn_save_imported_backup agvn_save_exported agvn_save_export_empty agvn_save_export_empty_html
        agvn_save_html_note agvn_save_error agvn_nc_luu_import_zip agvn_nc_luu_light_only agvn_save_import
        agvn_save_export agvn_ui_library_auto_backup agvn_ui_library_saves_global_on agvn_settings_saves_all_summary
        agvn_ui_library_no_backup agvn_ui_library_no_own_folder_whole agvn_ui_library_backup_done
        agvn_ui_library_backup_done_whole agvn_ui_library_backup_failed agvn_ui_library_backup_now""",
    "Saves when a game moves or changes": """
        agvn_import_new_version agvn_nc_luu_version_failed agvn_nc_luu_not_moved agvn_nc_lib_move_failed
        agvn_nc_lib_move_saves_unknown agvn_nc_lib_move_shared agvn_movie_wine10 agvn_movie_wine11
        agvn_nc_movie_over_wine10""",
    "What was not saved is lost": """
        agvn_movie_open_old agvn_gpu_refused_fix agvn_nc_quality_save_first agvn_nc_reload_detail
        agvn_nc_resume_detail agvn_nc_resume_failed agvn_nc_read_no_save""",
    "Updating or reinstalling the app": """
        agvn_update_available agvn_nc_update_ready_ask agvn_nc_update_note agvn_nc_setup_damaged
        do_you_want_to_reinstall_imagefs agvn_update_no_space""",
    "Room on the phone, broken files": """
        agvn_broken_files_message agvn_html_broken_message agvn_unpack_err_no_space agvn_redownload
        agvn_nc_light_fail_storage""",
}


def texts(lang):
    """Every string of the app in one language, as the player reads it."""
    folder, found = os.path.join(RES, "values" + ("-" + lang if lang else "")), {}
    for name in sorted(os.listdir(folder)):
        if name.endswith("strings.xml"):
            for el in ET.parse(os.path.join(folder, name)).getroot().iter("string"):
                text = "".join(el.itertext())
                for written, read in ("\\n", "\n"), ("\\'", "'"), ('\\"', '"'):
                    text = text.replace(written, read)
                found[el.get("name")] = text.strip()
    return found


def rows(lang, known):
    beside, now = known["" if lang == "en" else "en"], known[lang]
    head = ["No.", "About", "Vietnamese" if lang == "en" else "English", "The app says now (%s)" % LANGS[lang],
            "Better sentence (leave empty when it is right)", "Name (do not change)"]
    names = [(about, name) for about, group in GROUPS.items() for name in group.split()]
    return [head] + [[n, about, beside.get(name, ""), now.get(name, "(not translated)"), "", name]
                     for n, (about, name) in enumerate((x for x in names if x[1] in known[""]), 1)]


def main(folder=SHEETS):
    known = {lang: texts(lang) for lang in ["", *LANGS]}
    for name in " ".join(GROUPS.values()).split():
        if name not in known[""]:
            print("the app has no text named %s any more: left out" % name)
    os.makedirs(folder, exist_ok=True)
    for lang in LANGS:
        # with the mark of UTF-8: Excel reads the letters wrong without it
        with open(os.path.join(folder, lang + ".csv"), "w", encoding="utf-8-sig", newline="") as f:
            csv.writer(f, lineterminator="\n").writerows(rows(lang, known))
    print("%d sheets in %s" % (len(LANGS), folder))


if __name__ == "__main__":
    main(*sys.argv[1:2])
