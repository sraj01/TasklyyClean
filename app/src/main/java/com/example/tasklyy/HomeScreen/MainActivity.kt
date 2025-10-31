package com.example.tasklyy.HomeScreen

import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.semantics.text
import androidx.core.net.toUri
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.tasklyy.R
import com.example.tasklyy.Utils.GoogleSignInUtils
import com.example.tasklyy.databinding.ActivityMainBinding
// Dialog builder is no longer needed
// import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.navigation.NavigationView
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private val TAG = "MainActivity"
    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private val fragmentManager: FragmentManager = supportFragmentManager
    private val boardFragment = BoardFragment()

    private val calendarFragment = CalendarFragment()
    private val reportsFragment = ReportFragment()

    private var activeFragment: Fragment = boardFragment

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        val toggle = ActionBarDrawerToggle(
            this, binding.drawerlayout, binding.toolbar, R.string.open_nav, R.string.close_nav
        )
        binding.drawerlayout.addDrawerListener(toggle)
        toggle.syncState()
        binding.navigationDrawer.setNavigationItemSelectedListener(this)

        val headerView = binding.navigationDrawer.getHeaderView(0)
        val headerContainer =
            headerView.findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.drawer_header_container)
        observeUserData()
        headerContainer.setOnClickListener {
            startActivity(Intent(this, com.example.tasklyy.SettingsActivity::class.java))
            binding.drawerlayout.closeDrawer(GravityCompat.START)
        }

        binding.fab.setOnClickListener {
            startActivity(Intent(this, com.example.tasklyy.AddTaskScreen.AddTaskScreen::class.java))
        }

        setupFragments()
        setupBottomNavigation()
        if (savedInstanceState == null) {
            binding.bottomNavigation.selectedItemId = R.id.fragment_board
        }

        setupVersionTextInDrawer()    }


    private fun setupVersionTextInDrawer() {
        try {
            // Correctly find the TextView within the entire NavigationView
            val versionTextView = binding.navigationDrawer.findViewById<TextView>(R.id.tv_app_version_main)
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            versionTextView.text = packageInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            // Correctly find the TextView for the error case as well
            binding.navigationDrawer.findViewById<TextView>(R.id.tv_app_version_main)?.text = "N/A"
        }
    }
    private fun setupFragments() {
        Log.d(TAG, "setupFragments: STARTING")
        fragmentManager.beginTransaction().apply {
            add(R.id.fragment_container, reportsFragment, "3").hide(reportsFragment)
            Log.d(TAG, "setupFragments: Added and HIDDEN reportsFragment")
            add(R.id.fragment_container, calendarFragment, "2").hide(calendarFragment)
            Log.d(TAG, "setupFragments: Added and HIDDEN calendarFragment")

            add(R.id.fragment_container, boardFragment, "1")
            Log.d(TAG, "setupFragments: Added and HIDDEN boardFragment")
        }.commit()
        Log.d(TAG, "setupFragments: COMPLETE.")
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.background = null
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == binding.bottomNavigation.selectedItemId) {
                return@setOnItemSelectedListener false
            }

            when (item.itemId) {
                R.id.fragment_board -> {
                    Log.d(TAG, "BottomNav Clicked: Calling switchFragment for BoardFragment")
                    switchFragment(boardFragment)
                    true
                }

                R.id.fragment_calendar -> {
                    switchFragment(calendarFragment)
                    true
                }

                R.id.fragment_reports -> {
                    switchFragment(reportsFragment)
                    true

                }

                else -> {
                    switchFragment(boardFragment)
                    true
                }
            }
        }
    }


    private fun switchFragment(fragmentToShow: Fragment) {
        Log.d(TAG, "switchFragment: Attempting to switch to ${fragmentToShow.javaClass.simpleName}")
        Log.d(
            TAG,
            "switchFragment: Current activeFragment is ${activeFragment.javaClass.simpleName}"
        )
        if (fragmentToShow === activeFragment) {
            return

        }

        fragmentManager.beginTransaction()
            .hide(activeFragment)
            .show(fragmentToShow)
            .commit()
        Log.d(
            TAG,
            "switchFragment: Transaction committed. Hiding ${activeFragment.javaClass.simpleName}, Showing ${fragmentToShow.javaClass.simpleName}"
        )

        activeFragment = fragmentToShow
    }


    private fun observeUserData() {
        val headerView = binding.navigationDrawer.getHeaderView(0)
        val profileImageView = headerView.findViewById<ShapeableImageView>(R.id.profile_image)
        val usernameTextView = headerView.findViewById<TextView>(R.id.username_text)

        viewModel.currentUser.observe(this) { user ->
            if (user != null) {
                usernameTextView.text = user.userName
                user.profilePic?.let { uriString ->
                    profileImageView.setImageURI(uriString.toUri())
                } ?: run {
                    profileImageView.setImageResource(R.drawable.avatar_svgrepo_com)
                }
            }
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.user_signOut -> {
                binding.drawerlayout.closeDrawer(GravityCompat.START)
                Handler(Looper.getMainLooper()).postDelayed({
                    GoogleSignInUtils.signOutUser(this)
                }, 250)
                return true
            }

/*
            R.id.nav_app_version -> {
                return true
            }
*/
        }

        binding.drawerlayout.closeDrawer(GravityCompat.START)
        return true
    }




    override fun onBackPressed() {
        if (binding.drawerlayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerlayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressedDispatcher.onBackPressed()
        }
    }
}
