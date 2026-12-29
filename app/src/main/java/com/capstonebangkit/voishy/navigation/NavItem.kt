package com.capstonebangkit.voishy.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class NavItem(@StringRes val title: Int, @DrawableRes val icon: Int, val screen: Screen)
