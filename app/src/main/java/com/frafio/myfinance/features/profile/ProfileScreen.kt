package com.frafio.myfinance.features.profile

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.ConfirmationSheetDialog
import com.frafio.myfinance.core.data.model.User
import com.frafio.myfinance.core.components.rememberProfilePicturePainter
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.capitalizeWords
import com.frafio.myfinance.core.utils.getCurrencyIcon
import com.frafio.myfinance.features.profile.components.CurrencySheet
import com.frafio.myfinance.features.profile.components.EditFullNameSheet
import com.frafio.myfinance.features.profile.components.SelectProPicSheet
import kotlinx.coroutines.flow.collectLatest
import java.util.Currency

// TODO: show it once account deletion is implemented: confirm the identity again (password or Google), delete
//  purchases/{email} with its payments and incomes, then the Auth user and the local data; publish the deletion
//  request page on GitHub Pages and bring back the confirmation test.
private const val SHOW_DELETE_ACCOUNT = false

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel,
    initialUser: User? = null,
    initialProfilePicture: Bitmap? = null,
    onManageLabels: () -> Unit,
    onManageCategories: () -> Unit,
    onChangePassword: () -> Unit,
    onCredits: () -> Unit
) {
    val userState by viewModel.user.collectAsStateWithLifecycle()
    val profilePictureState by viewModel.profilePicture.collectAsStateWithLifecycle()

    // Preserve user data during logout transition to avoid "flashing"
    var lastUser by remember { mutableStateOf(initialUser) }
    if (userState != null) {
        lastUser = userState
    }
    val user = userState ?: lastUser

    var lastProfilePicture by remember { mutableStateOf(initialProfilePicture) }
    if (profilePictureState != null) {
        lastProfilePicture = profilePictureState
    }
    val profilePicture = profilePictureState ?: lastProfilePicture

    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val isDynamicColorChecked by viewModel.isSwitchDynamicColorChecked.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    val currencyCode = userPreferences?.currencyCode ?: "EUR"

    var showEditFullNameSheet by remember { mutableStateOf(false) }
    var showSelectProPicSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showDeleteAccountSheet by remember { mutableStateOf(false) }

    EditFullNameSheet(
        show = showEditFullNameSheet,
        fullName = user?.fullName ?: "",
        onDismiss = {
            if (showEditFullNameSheet) {
                showEditFullNameSheet = false
            }
        },
        onEditFullName = { viewModel.editFullName(it) }
    )

    SelectProPicSheet(
        show = showSelectProPicSheet,
        googlePicture = profilePicture,
        currentProPic = userPreferences?.proPicChoice,
        onDismiss = {
            if (showSelectProPicSheet) {
                showSelectProPicSheet = false
            }
        },
        onSelectPhoto = {
            viewModel.setProPicChoice(it)
            showSelectProPicSheet = false
        }
    )

    ConfirmationSheetDialog(
        show = showDeleteAccountSheet,
        onDismiss = { showDeleteAccountSheet = false },
        headerText = R.string.delete_account_confirmation,
        actionIcon = R.drawable.ic_delete_outline,
        actionText = R.string.delete_permanently,
        onActionClick = { showDeleteAccountSheet = false }, // Deletion not implemented yet
        destructive = true
    )

    CurrencySheet(
        show = showCurrencySheet,
        onDismiss = { showCurrencySheet = false },
        onCurrencySelected = {
            viewModel.setCurrencyCode(it)
            showCurrencySheet = false
        },
        currencyCode = currencyCode
    )

    LaunchedEffect(viewModel.scrollToTop) {
        viewModel.scrollToTop.collectLatest {
            scrollState.animateScrollTo(0)
        }
    }

    ProfileContent(
        modifier = modifier,
        user = user,
        profilePicture = profilePicture,
        proPicChoice = userPreferences?.proPicChoice,
        versionName = viewModel.versionName,
        isDynamicColorAvailable = viewModel.isDynamicColorAvailable,
        isDynamicColorChecked = isDynamicColorChecked,
        scrollState = scrollState,
        onSelectProPic = { showSelectProPicSheet = true },
        onEditFullName = { showEditFullNameSheet = true },
        onDynamicColorChanged = { viewModel.setDynamicColor(it) },
        onManageLabels = onManageLabels,
        onManageCategories = onManageCategories,
        onSelectCurrency = { showCurrencySheet = true },
        onChangePasswordClick = onChangePassword,
        onDeleteAccount = { showDeleteAccountSheet = true },
        onCredits = onCredits,
        currencyCode = currencyCode
    )
}

@Composable
internal fun ProfileContent(
    modifier: Modifier = Modifier,
    user: User?,
    profilePicture: Bitmap?,
    proPicChoice: String?,
    versionName: String,
    isDynamicColorAvailable: Boolean,
    isDynamicColorChecked: Boolean,
    scrollState: ScrollState,
    onSelectProPic: () -> Unit,
    onEditFullName: () -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onManageLabels: () -> Unit,
    onManageCategories: () -> Unit,
    onSelectCurrency: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onDeleteAccount: () -> Unit,
    onCredits: () -> Unit,
    currencyCode: String
) {
    Column(
        modifier = modifier
            .testTag("profile_scroll")
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        ProfileHeader(user = user, profilePicture = profilePicture, proPicChoice = proPicChoice)

        Spacer(modifier = Modifier.height(32.dp))

        ProfileCards(
            user = user,
            versionName = versionName,
            isDynamicColorAvailable = isDynamicColorAvailable,
            isDynamicColorChecked = isDynamicColorChecked,
            onSelectProPic = onSelectProPic,
            onEditFullName = onEditFullName,
            onDynamicColorChanged = onDynamicColorChanged,
            onManageLabels = onManageLabels,
            onManageCategories = onManageCategories,
            onSelectCurrency = onSelectCurrency,
            onChangePasswordClick = onChangePasswordClick,
            onDeleteAccount = onDeleteAccount,
            onCredits = onCredits,
            currencyCode = currencyCode
        )
    }
}

@Composable
private fun ProfileHeader(user: User?, profilePicture: Bitmap?, proPicChoice: String?) {
    val painter = rememberProfilePicturePainter(proPicChoice, profilePicture)
    Image(
        painter = painter,
        contentDescription = null,
        modifier = Modifier
            .size(120.dp)
            .clip(CircleShape),
        contentScale = ContentScale.Crop
    )

    Text(
        text = user?.fullName ?: "",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
    )

    Text(
        text = user?.email ?: "",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ProfileCards(
    user: User?,
    versionName: String,
    isDynamicColorAvailable: Boolean,
    isDynamicColorChecked: Boolean,
    onSelectProPic: () -> Unit,
    onEditFullName: () -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onManageLabels: () -> Unit,
    onManageCategories: () -> Unit,
    onSelectCurrency: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onDeleteAccount: () -> Unit,
    onCredits: () -> Unit,
    currencyCode: String
) {
    val colors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        text = stringResource(id = R.string.profile),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    var expanded by rememberSaveable { mutableStateOf(false) }

    val googleLinked = user?.isGoogleLinked == true
    val emailLinked = user?.hasPassword == true

    val editProfileCount = if (SHOW_DELETE_ACCOUNT) 5 else 4
    val expandState = stringResource(id = if (expanded) R.string.expanded else R.string.collapsed)
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = { expanded = !expanded },
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = 0,
            count = if (expanded) editProfileCount else 3,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_person_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(id = R.string.edit_profile),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (expanded)
                            MaterialTheme.colorScheme.surface
                        else
                            MaterialTheme.colorScheme.surfaceContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = if (expanded)
                            R.drawable.ic_keyboard_arrow_up_filled
                        else
                            R.drawable.ic_keyboard_arrow_down_filled
                    ),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_edit_profile")
            .semantics { stateDescription = expandState }
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp),
    )
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
        exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
    ) {
        Column {
            SegmentedListItem(
                verticalAlignment = Alignment.CenterVertically,
                onClick = onSelectProPic,
                colors = colors,
                shapes = ListItemDefaults.segmentedShapes(
                    index = 1,
                    count = editProfileCount,
                    defaultShapes = ListItemDefaults.shapes()
                ),
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_face_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                content = {
                    Text(
                        text = stringResource(id = R.string.edit_propic),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 2.dp),
            )

            SegmentedListItem(
                verticalAlignment = Alignment.CenterVertically,
                onClick = onEditFullName,
                colors = colors,
                shapes = ListItemDefaults.segmentedShapes(
                    index = 2,
                    count = editProfileCount,
                    defaultShapes = ListItemDefaults.shapes()
                ),
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_edit_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                content = {
                    Text(
                        text = stringResource(id = R.string.edit_full_name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 2.dp),
            )

            SegmentedListItem(
                verticalAlignment = Alignment.CenterVertically,
                onClick = onChangePasswordClick,
                colors = colors,
                shapes = ListItemDefaults.segmentedShapes(
                    index = 3,
                    count = editProfileCount,
                    defaultShapes = ListItemDefaults.shapes()
                ),
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_password_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                content = {
                    Text(
                        text = stringResource(id = R.string.change_password),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_change_password")
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (SHOW_DELETE_ACCOUNT) 2.dp else 16.dp),
            )

            if (SHOW_DELETE_ACCOUNT) SegmentedListItem(
                verticalAlignment = Alignment.CenterVertically,
                onClick = onDeleteAccount,
                colors = colors,
                shapes = ListItemDefaults.segmentedShapes(
                    index = 4,
                    count = editProfileCount,
                    defaultShapes = ListItemDefaults.shapes()
                ),
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_person_remove_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                content = {
                    Text(
                        text = stringResource(id = R.string.delete_account),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_delete_account")
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            )
        }
    }

    // Provider Card
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = {},
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = if (expanded) 0 else 1,
            count = if (expanded) 2 else 3,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = when {
                            googleLinked && emailLinked -> R.drawable.ic_google
                            googleLinked -> R.drawable.ic_google
                            else -> R.drawable.ic_mail_filled
                        }
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(
                    id = when {
                        googleLinked && emailLinked -> R.string.sign_up_google_email
                        googleLinked -> R.string.sign_up_provider
                        else -> R.string.sign_up_email
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp)
    )

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = {},
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = if (expanded) 1 else 2,
            count = if (expanded) 2 else 3,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_today_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(
                    id = R.string.signUpDate,
                    user?.getCreationDataString() ?: ""
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp)
    )

    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        text = stringResource(id = R.string.manage),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    val currencyName = remember(currencyCode) {
        runCatching { Currency.getInstance(currencyCode).displayName.capitalizeWords() }.getOrDefault(currencyCode)
    }

    val manageItemCount = 2
    val preferencesItemCount = (if (isDynamicColorAvailable) 1 else 0) + 2

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = onManageCategories,
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = 0,
            count = manageItemCount,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_grid_3x3_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(id = R.string.categories),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = stringResource(id = R.string.manage_categories_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_manage_categories")
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp),
    )

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = onManageLabels,
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = 1,
            count = manageItemCount,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_sell_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(id = R.string.labels),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = stringResource(id = R.string.manage_labels_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_manage_labels")
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp),
    )

    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        text = stringResource(id = R.string.preferences),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = onSelectCurrency,
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = 0,
            count = preferencesItemCount,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = getCurrencyIcon(currencyCode)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(id = R.string.change_currency),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = currencyName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_change_currency")
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp),
    )

    if (isDynamicColorAvailable) {
        SegmentedListItem(
            verticalAlignment = Alignment.CenterVertically,
            onClick = {},
            colors = colors,
            shapes = ListItemDefaults.segmentedShapes(
                index = 1,
                count = preferencesItemCount,
                defaultShapes = ListItemDefaults.shapes()
            ),
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_palette_filled),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            },
            content = {
                Text(
                    text = stringResource(id = R.string.use_dynamic_color),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(id = R.string.use_dynamic_color_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingContent = {
                Switch(
                    checked = isDynamicColorChecked,
                    onCheckedChange = onDynamicColorChanged,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 2.dp)
        )
    }

    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = onCredits,
        colors = colors,
        shapes = ListItemDefaults.segmentedShapes(
            index = if (isDynamicColorAvailable) 2 else 1,
            count = preferencesItemCount,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_info_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = stringResource(id = R.string.about),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = versionName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_right_filled),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_credits")
            .padding(horizontal = 16.dp),
    )

    Spacer(modifier = Modifier.height(112.dp)) // Floating Action Button space
}

@Preview(showBackground = true)
@Composable
fun ProfilePreview() {
    MyFinanceTheme {
        ProfileContent(
            user = User(
                fullName = "John Doe",
                email = "john.doe@example.com",
                photoUrl = null,
                creationDay = 1,
                creationMonth = 1,
                creationYear = 2023,
                isGoogleLinked = true,
                hasPassword = true
            ),
            profilePicture = null,
            proPicChoice = null,
            versionName = "MyFinance 1.0.0",
            isDynamicColorAvailable = true,
            isDynamicColorChecked = false,
            scrollState = rememberScrollState(),
            onSelectProPic = {},
            onEditFullName = {},
            onDynamicColorChanged = {},
            onManageLabels = {},
            onManageCategories = {},
            onSelectCurrency = {},
            onChangePasswordClick = {},
            onDeleteAccount = {},
            onCredits = {},
            currencyCode = "EUR"
        )
    }
}
