# Changelog

## 5.7.0

### Features

- Move the incomes title to the top bar when scrolling
- Animate adding and removing chips
- Blend the icon colors when selecting a label
- Fade the error messages of the add and change password screens
- Fade the loading bar in and out
- Use the real weights of the font instead of an artificial bold
- Give all the list titles the same style and spacing
- Show the label icons in the add screen
- Move the date of the detail screens to the top bar when scrolling

### Bug fixes

- Shrink the expense back when its last label with an icon is removed
- Keep the error message visible while it fades out

## 5.6.0

### Features

- Choose an icon or an emoji for each label
- Show the selected and latest labels first in the label sheet
- Expand the currency sheet when showing all the currencies

### Bug fixes

- Scroll to the end of the sheets that almost fill the screen
- Align the category and currency grids with the rest of their sheets

## 5.5.1

### Bug fixes

- Stop cropping the start of the budget indicator

## 5.5.0

### Features

- Fade between the content and the empty view
- Animate adding and deleting expenses and incomes
- Scroll smoothly to the saved transaction
- Merge the labels and manage labels screens, with the unused labels first
- Animate adding and deleting a label, and scroll to the new one
- Describe the categories and labels entries

### Bug fixes

- Keep the position of expenses and incomes when coming back

## 5.4.0

### Features

- Link the source code and issue tracker under the author
- Show the app version at the bottom of the page
- Show the selected currency under its row
- Split the settings into Manage and Preferences, with an About row
- Describe what the dynamic colors switch does

### Bug fixes

- Keep credits and profile rows on one line with centred icons

## 5.3.0

### Features

- Add the credits screen, reachable from the profile
- List the open source licences with AboutLibraries

### Bug fixes

- Keep sheet header texts on one line

## 5.2.8

- Categories screen can switch between monthly and annual spending, with a Monthly / Annual toggle under the share bar
- Annual categories compare each category with the same months of the previous year
- Category Details opened from the annual view shows the year: annual total, monthly average over the tracked months, peak month, share of the year, biggest, most frequent and by label
- Category Details most frequent expenses refer to the selected month
- Section titles in Category Details no longer repeat the period
- "See all expenses" also filters the selected month or year, in addition to the category
- Categories and Labels top bar icons tinted like the other secondary icons

## 5.2.7

- Categories info can be reached from Categories stats screen
- Events strings moved from enums to strings.xml

## 5.2.6

- Text fields migrated to the state-based API: login and sign-up, search, reset password, budget, full name and manage labels
- Labels screen manage button and icons switched to outline style
- Dependencies updated, compileSdk raised to 37.2

## 5.2.5

- Action button color changed in LabelsScreen
- Minor bugfixes

## 5.2.4

- SnackBar added to Categories, Category Details, Labels, Label Details, Frequent Expenses and Manage Categories screens
- Welcome snackbar shows the profile picture
- Profile picture downloaded once, at login
- Logging out right after logging in no longer keeps the old account's data
- Minor bug fixes

## 5.2.3

- Bar and Pie charts deselection uniformed

## 5.2.2

- Labels screen added, opened from the Expenses labels button
- Manage labels reachable from the Labels screen top bar, as well as from Profile
- Label Details screen added: total, date range, average per active day and per expense, weekend share, most expensive day, expenses by category, biggest and most frequent expenses

## 5.2.1

- Line chart added to the chart library
- Category Details trend shown as a line chart
- Bar and line charts show the average of the shown months when nothing is selected
- Bar chart starts with nothing selected; tapping the selected bar shows the average again
- Chart library code re-arranged in packages

## 5.1.9

- Pie chart click animation follows the button group guidelines
- Pie chart selected icon configurable and morphs from base icon
- Dashboard pie chart selected category icon takes a VerySunny shape


## 5.1.8

- Text fade removed from the dashboard cards, the pie chart centre and the bar chart header
- Pie chart selected arc only thickens, without getting longer
- Pie chart pressed arc grows and squares its ends while its neighbours make room, like a button group
- README screenshots show the app at phone size, with its navigation
- Baseline profile generation no longer fails when the app redraws an element mid-step

## 5.1.7

- Pie chart selection reworked: keyboard support, no flash while scrolling, distinct press feedback
- Pie chart taps in the gaps select the nearest arc
- Pie chart inner circle deselects the arc
- Pie chart centre label and value animated
- Bar chart header animated
- Chart and category animations aligned to the Material motion scheme
- Annual balance and budget card values animated
- Google picture in the profile picture sheet shown from the local copy
- Coil removed

## 5.1.6

- Chart library added
- Bar chart paddings updated
- Missing data in bar chart produces no bar
- Bar chart button group dynamically shown
- Category Details bar chart updated
- Golden registration updated (full screen + sheets)

## 5.1.5
- Baseline profile generation and release automated via GitHub workflow
- record-screenshots github workflow removed

## 5.1.4
- Animations added in Bar Chart
- Several visualizations (Auto, 6M, 1Y, 2Y) added to bar chart in dashboard

## 5.1.3
- Most Frequent screen added

## 5.1.2
- Animation removed on CategoriesScreen startup
- Category Management screen added in Profile

## 5.1.1
- Categories Screen animated
- Minor bugfix

## 5.1.0
- CategoriesScreen updated
- CategoryDetailScreen added

## 5.0.5
- Categories and Labels buttons added to ExpensesScreen

## 5.0.4
- CI/CD added
- Lint checks added
- Firebase mock tests added
- All screens adapt to keyboard
- Some components refactored

## 5.0.3
- Instrumented tests added
- Minor bugfix

## 5.0.2
- Unit tests added
- Minor bugfix

## 5.0.1
- Release APK
- Baseline Profiles added
- R8 enabled
- Items re-arranged in Profile screen
- Auth screen keyboard bugfix

## 4.13.16
- Categories description screen added
- Labels screens adapted to large screens
- Snackbar undo behavior updated
- Dashboard data retrieval updated

## 4.13.15
- Transactions can now be duplicated
- Confirmation Sheet added for transactions and labels deletion, and for reset password

## 4.13.14
- Transactions updatedAt field normalized to UTC
- New expense and new income shortcuts added

## 4.13.13
- Authentication item in ProfileScreen now shows all enabled providers
- Password change and reset added in ProfileScreen
- Reset password sheet automatically takes email in AuthScreen
- AddScreen text fields updated to state-based
- Minor bugfixes and changes
