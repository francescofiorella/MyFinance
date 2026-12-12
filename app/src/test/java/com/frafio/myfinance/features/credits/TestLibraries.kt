package com.frafio.myfinance.features.credits

import com.mikepenz.aboutlibraries.Libs

// A fixed set, so screen tests and goldens don't change with every dependency update.
internal const val TEST_LICENSE_TEXT = "Permission is hereby granted to use the Test Library."
internal const val LINK_ONLY_LICENSE_URL = "https://example.com/terms"

internal fun testLibraries(): Libs = Libs.Builder().withJson(
    """
    {
      "libraries": [
        {
          "uniqueId": "com.example:alpha",
          "artifactVersion": "1.2.0",
          "name": "Alpha Library",
          "developers": [{ "name": "Alpha Inc." }],
          "licenses": ["Apache-2.0"]
        },
        {
          "uniqueId": "com.example:beta",
          "artifactVersion": "3.0.1",
          "name": "Beta Library",
          "developers": [{ "name": "Beta Ltd." }],
          "licenses": ["TEST"]
        },
        {
          "uniqueId": "com.example:gamma",
          "artifactVersion": "2.0.3",
          "name": "Gamma Library",
          "developers": [],
          "licenses": ["LINK"]
        }
      ],
      "licenses": {
        "Apache-2.0": {
          "name": "Apache License 2.0",
          "url": "https://spdx.org/licenses/Apache-2.0.html",
          "spdxId": "Apache-2.0",
          "hash": "Apache-2.0",
          "content": "Licensed under the Apache License, Version 2.0."
        },
        "TEST": {
          "name": "Test License",
          "url": "https://example.com/license",
          "hash": "TEST",
          "content": "$TEST_LICENSE_TEXT"
        },
        "LINK": {
          "name": "Link Only Terms",
          "url": "$LINK_ONLY_LICENSE_URL",
          "hash": "LINK"
        }
      }
    }
    """.trimIndent()
).build()
