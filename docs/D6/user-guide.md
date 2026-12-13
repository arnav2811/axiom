# Footprint Lens user guide

## Open the app

Extract `Footprint_Lens_D6.zip` and use Java 21 with a graphical desktop.
On Windows, open `Run-D6.cmd`. On Linux or macOS, run `sh Run-D6.sh`
from the extracted folder. JavaFX is bundled. Linux needs GTK.

For a practice run, add `--demo` to the launch command. This opens a
temporary copy of fictional data. In **Monthly review**, enter
`2027-03` and leave the scope set to **Household**.

## Record an activity

Open **Log activity**, choose a category, and enter the amount in the
shown unit. **Household** is shared, and **Personal** identifies an entry
you make for yourself. Use **Protect this choice from suggestions** when
there is a constraint, such as a safety or medical need.

For electricity, a factor estimates emissions and an electricity rate
estimates variable cost. Add either only when you have an assumption you
can name. **Unavailable** means there is no applicable estimate. Choose
**Review activity**, check the details, then **Save**. **Back to draft**
lets you change the inputs first. **Repeat last entry** opens a new review
with the last compatible quantity and your current scope settings.

Use **हिन्दी** or **English** in the header to change language. The form
keeps the current draft. Use a dot for decimals in either language.

## Review and compare

In **Monthly review**, enter a calendar month as `YYYY-MM`. Check the
scope and category rows. Totals count recorded estimates only. CO₂ and
CO₂e have separate totals. A zero result uses a factor, while an
unavailable result has no valid estimate.

Select a saved record and enter an **Alternative quantity**. Use
**Compare quantities** or adjust the slider. The demo's 168 kWh record
compared with 147 kWh shows an estimated difference of 15.04 kg CO₂ and
INR 168.00 under the saved example assumptions. Review is read-only.
Comparison is disabled for protected records and records without a factor.

If an optional suggestion is shown, **Choose**, **Defer**, or **Not
feasible** records your answer for the session. The answer has no effect
on your saved estimates.

## Show your own measured use or export

With a shared electricity or water record selected, enter your own
measured quantity in its unit and choose **Show my own use**. **Hide my own
use**, a new selection, leaving the tab, or restarting clears the view.
The shared amount remains the communal total. Existing personal entries
from other sessions stay hidden in D6. The app relies on the privacy of
your local computer and record file.

Check the month and scope, then select **Review CSV export**. Check the
record count and choose a new `.csv` filename with **Browse** or type its
full path. **Save** writes recorded quantities, units and assumptions
locally. The export excludes private notes and the temporary measured-use
view. You can cancel with **Cancel** or Esc. Treat a saved export as a
separate copy. Hiding your measured use does not change files already saved.

## Keyboard and local data

Use Tab and Shift+Tab to move between controls, arrows in lists and the
slider, and Space to activate a focused button. Scroll as needed in a
small window. The default store is `~/.footprint-lens/d6-records.csv`.
For a damaged file or failed save, keep the original. Back it up and
check the location or permissions before relaunching. To try prior data,
launch D6 with `-Dfootprint.lens.store` pointing to a **copy** of that CSV
as a JVM option, for example through `JAVA_TOOL_OPTIONS`.

## Choose a comfortable view

Press **F1** for Guide. Use **Ctrl** on Windows or Linux and **Command**
on macOS with **1** to log, **2** to inspect saved records or **3** to
review a month. Press **Esc** to return from Guide. Switch between English
and हिन्दी in the top bar. Under **Display**, try larger text, higher
contrast or both. Narrow windows stack the entry and preview panels.
Your view settings apply to this session. No disability or identity
information is required. In Monthly review, use the five section buttons
to skip directly to an action. Changing the month or scope changes which
records you are reviewing. Check both before exporting.

## Read an export on a smaller screen

Open the extracted **companion/index.html** with its sibling files in a
browser. Start with the fictional example. To view your own audit, choose
the CSV you deliberately exported from Monthly review. On another device
you must transfer the companion folder and any authorised CSV yourself.
There is no account or automatic sync. Search and filter within the
selected export. An unavailable estimate means information is missing.
Do not count it as zero. Return to the desktop app to edit records.
Close the tab and remove temporary copies from shared devices.

## Read the summary

In **Display**, choose **Dark appearance** for a low-light room or
**Reduce motion** to skip the tab fade. High contrast takes priority
over dark appearance. The app restores your preferred appearance when
you switch high contrast off.

In **Monthly review**, check **Records with estimates** before interpreting
a total. For example, 3 / 4 means one record has no estimate. A measured
zero counts towards coverage. Read CO₂ and CO₂e separately. Adding them
can give a misleading total. If the chosen scope has no records, check
the selected month and scope before changing any data.
