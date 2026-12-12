# Notices and data licences

Haske Mus'haf: Quran bundles the data below in `app/src/main/assets/databases/quran.db`. The database is built by `tools/build_db.py`.

## Quran text (Tanzil)

The Arabic text is stored verbatim in the `ayah.text_ar` column. The `text_ar_display` column is a display copy for surahs that show the basmala as a separate heading. It omits the basmala at the start of ayah 1 and changes nothing else. The app shows the source as Tanzil Project and links to https://tanzil.net.

```
# PLEASE DO NOT REMOVE OR CHANGE THIS COPYRIGHT BLOCK
#====================================================================
#
#  Tanzil Quran Text (Uthmani, Version 1.1)
#  Copyright (C) 2007-2025 Tanzil Project
#  License: Creative Commons Attribution 3.0
#
#  This copy of the Quran text is carefully produced, highly
#  verified and continuously monitored by a group of specialists
#  at Tanzil Project.
#
#  TERMS OF USE:
#
#  - Permission is granted to copy and distribute verbatim copies
#    of this text, but CHANGING IT IS NOT ALLOWED.
#
#  - This Quran text can be used in any website or application,
#    provided that its source (Tanzil Project) is clearly indicated,
#    and a link is made to tanzil.net to enable users to keep
#    track of changes.
#
#  - This copyright notice shall be included in all verbatim copies
#    of the text, and shall be reproduced appropriately in all files
#    derived from or containing substantial portion of this text.
#
#  Please check updates at: http://tanzil.net/updates/
#
#====================================================================
```

## Page, juz and hizb data (Tanzil)

```
// Quran Metadata (ver 1.0)
// Copyright (C) 2008-2009 Tanzil.info
// License: Creative Commons Attribution 3.0
```

## Hausa translation (Sheikh Abubakar Mahmoud Gumi)

Taken from Tanzil's translation collection. Tanzil states that its translations are provided for non-commercial purposes only. Any other use needs permission from the translator or publisher.

```
# --------------------------------------------------------------------
#
#  Quran Translation
#  Name: Gumi
#  Translator: Abubakar Mahmoud Gumi
#  Language: Hausa
#  ID: ha.gumi
#  Last Update: August 16, 2010
#  Source: Tanzil.net
#
# --------------------------------------------------------------------
```

## Fonts

Amiri Quran and Noto Sans are used under the SIL Open Font License 1.1. The licence texts are in `app/src/main/assets/licenses/`.
