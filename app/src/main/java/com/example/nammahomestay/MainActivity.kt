package com.example.nammahomestay

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppNavigation() }
    }
}

//////////////////////////////////////////////////////////////
// NAVIGATION
//////////////////////////////////////////////////////////////

@Composable
fun AppNavigation() {
    var screen by remember { mutableStateOf("login") }
    var isOwner by remember { mutableStateOf(false) }

    when (screen) {
        "login" -> LoginScreen {
            isOwner = it
            screen = "home"
        }
        "home" -> HomeScreen(
            isOwner,
            onLogout = { screen = "login" },
            onProfile = { screen = "profile" },
            onGuide = { screen = "guide" }
        )
        "profile" -> ProfileScreen { screen = "home" }
        "guide" -> GuideScreen { screen = "home" }
    }

}

//////////////////////////////////////////////////////////////
// LOGIN
//////////////////////////////////////////////////////////////

@Composable
fun LoginScreen(onLogin: (Boolean) -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("🏡 Namma HomeStay", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(30.dp))

        Button(onClick = { onLogin(true) }, modifier = Modifier.fillMaxWidth()) {
            Text("Login as Owner")
        }

        Spacer(Modifier.height(10.dp))

        Button(onClick = { onLogin(false) }, modifier = Modifier.fillMaxWidth()) {
            Text("Continue as User")
        }
    }

}

//////////////////////////////////////////////////////////////
// DATA
//////////////////////////////////////////////////////////////

data class MenuItem(
    var id: String? = "",
    var name: String? = "",
    var price: Int? = 0,
    var imageUrl: String? = ""
)

data class Order(
    var id: String? = "",
    var itemName: String? = "",
    var userName: String? = "",
    var userPhone: String? = "",
    var status: String? = "Pending"
)

data class Inquiry(
    var id: String? = "",
    var name: String? = "",
    var phone: String? = "",
    var message: String? = ""
)
data class Room(
    var id: String? = "",
    var name: String? = "",
    var price: Int? = 0,
    var imageUrl: String? = "",
    var available: Boolean? = true
)
//////////////////////////////////////////////////////////////
// HOME SCREEN
//////////////////////////////////////////////////////////////

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isOwner: Boolean,
    onLogout: () -> Unit,
    onProfile: () -> Unit,
    onGuide: () -> Unit
) {

    val context = LocalContext.current
    val db = FirebaseDatabase.getInstance("https://nammahomesaty-default-rtdb.asia-southeast1.firebasedatabase.app/")
    val menuRef = db.getReference("menus")
    val orderRef = db.getReference("orders")
    val inquiryRef = db.getReference("inquiries")
    val roomRef = db.getReference("rooms")
    val storage = FirebaseStorage.getInstance()

    var menuList by remember { mutableStateOf(listOf<MenuItem>()) }
    var orderList by remember { mutableStateOf(listOf<Order>()) }
    var inquiryList by remember { mutableStateOf(listOf<Inquiry>()) }
    var roomList by remember { mutableStateOf(listOf<Room>()) }
    var showDialog by remember { mutableStateOf(false) }
    var showRoomDialog by remember {
        mutableStateOf(false)
    }

    var showBooking by remember { mutableStateOf(false) }
    var showInquiryDialog by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }

    var userName by remember { mutableStateOf("") }
    var userPhone by remember { mutableStateOf("") }


    var inquiryName by remember { mutableStateOf("") }
    var inquiryPhone by remember { mutableStateOf("") }
    var inquiryMessage by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var roomPrice by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<MenuItem?>(null) }
    var selectedRoom by remember { mutableStateOf<Room?>(null) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { imageUri = it }

//////////////////////////////////////////////////////////
// LOAD DATA
//////////////////////////////////////////////////////////

    LaunchedEffect(Unit) {
        roomRef.addValueEventListener(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                val list = mutableListOf<Room>()

                snapshot.children.forEach {

                    val room = it.getValue(Room::class.java)

                    room?.id = it.key

                    room?.let { list.add(it) }
                }

                roomList = list
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        inquiryRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Inquiry>()
                snapshot.children.forEach {
                    val inquiry = it.getValue(Inquiry::class.java)
                    inquiry?.id = it.key
                    inquiry?.let { list.add(it) }
                }
                inquiryList = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        menuRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<MenuItem>()
                snapshot.children.forEach {
                    val item = it.getValue(MenuItem::class.java)
                    item?.id = it.key
                    item?.let { list.add(it) }
                }
                menuList = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        orderRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Order>()
                snapshot.children.forEach {
                    val order = it.getValue(Order::class.java)
                    order?.id = it.key
                    order?.let { list.add(it) }
                }
                orderList = list
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

//////////////////////////////////////////////////////////
// UI
//////////////////////////////////////////////////////////

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🏡 Namma HomeStay") },
                actions = {
                    Text("Guide", Modifier.clickable { onGuide() }.padding(10.dp))
                    Text("Profile", Modifier.clickable { onProfile() }.padding(10.dp))
                    Text("Logout", Modifier.clickable { onLogout() }.padding(10.dp))
                }
            )
        },
        floatingActionButton = {

            if (isOwner) {

                Column {

                    FloatingActionButton(
                        onClick = {
                            showRoomDialog = true
                        }
                    ) {
                        Text("🛏")
                    }

                    Spacer(Modifier.height(12.dp))

                    FloatingActionButton(
                        onClick = {
                            showDialog = true
                        }
                    ) {
                        Text("+")
                    }
                }
            }
        }
    ) { padding ->

        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.background(Color(0xFFF8F5F0))
        ) {

            item {
                Image(
                    painter = painterResource(R.drawable.home),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentScale = ContentScale.Crop
                )
            }
            item {

                Text(
                    "🛏 Available Rooms",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(12.dp)
                )
            }
            items(roomList) { room ->

                Card(
                    modifier = Modifier.padding(10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(Color.White)
                ) {

                    Column(Modifier.padding(10.dp)) {

                        if (!room.imageUrl.isNullOrEmpty()) {

                            AsyncImage(
                                model = room.imageUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Text(room.name ?: "")

                        Text("₹${room.price}")

                        Text(
                            if (room.available == true)
                                "🟢 Available"
                            else
                                "🔴 Booked"
                        )

                        Spacer(Modifier.height(10.dp))

                        if (!isOwner && room.available == true) {

                            Button(
                                onClick = {

                                    roomRef.child(room.id!!)
                                        .child("available")
                                        .setValue(false)

                                    val bookingId = orderRef.push().key!!

                                    val order = Order(
                                        bookingId,
                                        "Room Booking: ${room.name}",
                                        "Room Guest",
                                        "9876543210",
                                        "Booked"
                                    )

                                    orderRef.child(bookingId)
                                        .setValue(order)

                                    Toast.makeText(
                                        context,
                                        "Room Booked!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Book Room")
                            }
                        }

                        if (isOwner) {

                            Row {

                                Text(
                                    "Edit",
                                    color = Color.Blue,
                                    modifier = Modifier.clickable {

                                        roomName = room.name ?: ""
                                        roomPrice = room.price.toString()

                                        selectedRoom = room

                                        showRoomDialog = true
                                    }
                                )

                                Spacer(Modifier.width(16.dp))

                                Text(
                                    "Delete",
                                    color = Color.Red,
                                    modifier = Modifier.clickable {

                                        roomRef.child(room.id!!)
                                            .removeValue()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            items(menuList) { item ->


                Card(
                    modifier = Modifier.padding(10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(Color.White)
                ) {

                    Column(Modifier.padding(10.dp)) {

                        if (!item.imageUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Text(item.name ?: "")
                        Text("₹${item.price}")

                        if (!isOwner) {

                            Button(
                                onClick = {
                                    selectedItem = item
                                    showBooking = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Book Now") }

                            Button(
                                onClick = { showInquiryDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Send Inquiry") }
                        }

                        if (isOwner) {
                            Row {

                                Text("Edit",
                                    color = Color.Blue,
                                    modifier = Modifier.clickable {
                                        name = item.name ?: ""
                                        price = item.price.toString()
                                        selectedItem = item
                                        showDialog = true
                                    })

                                Spacer(Modifier.width(16.dp))

                                Text("Delete",
                                    color = Color.Red,
                                    modifier = Modifier.clickable {
                                        menuRef.child(item.id!!).removeValue()
                                    })
                            }
                        }
                    }
                }
            }

            if (isOwner) {

                item { Text("📦 Orders", Modifier.padding(10.dp)) }

                items(orderList) { order ->
                    Card(Modifier.padding(10.dp)) {
                        Column(Modifier.padding(10.dp)) {
                            Text("🍽 ${order.itemName}")
                            Text("👤 ${order.userName}")
                            Text("📞 ${order.userPhone}")
                            Text("Status: ${order.status}")

                            Row {
                                Text("Accept", color = Color.Green,
                                    modifier = Modifier.clickable {
                                        orderRef.child(order.id!!).child("status")
                                            .setValue("Accepted")
                                    })

                                Spacer(Modifier.width(16.dp))

                                Text("Reject", color = Color.Red,
                                    modifier = Modifier.clickable {
                                        orderRef.child(order.id!!).child("status")
                                            .setValue("Rejected")
                                    })
                            }
                        }
                    }
                }

                item {
                    Text("📞 Inquiries", Modifier.padding(12.dp))
                }

                items(inquiryList) { inquiry ->
                    Card(Modifier.padding(12.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("👤 ${inquiry.name}")
                            Text("📞 ${inquiry.phone}")
                            Text("💬 ${inquiry.message}")
                            Spacer(Modifier.height(10.dp))

                            Button(
                                onClick = { },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📞 Call Traveler")
                            }
                        }
                    }
                }
            }
        }
    }
    if (showRoomDialog) {

        AlertDialog(

            onDismissRequest = {
                showRoomDialog = false
            },

            title = {
                Text("Add / Edit Room")
            },

            text = {

                Column {

                    OutlinedTextField(
                        roomName,
                        { roomName = it },
                        label = {
                            Text("Room Name")
                        }
                    )

                    OutlinedTextField(
                        roomPrice,
                        { roomPrice = it },
                        label = {
                            Text("Room Price")
                        }
                    )

                    Button(
                        onClick = {
                            launcher.launch("image/*")
                        }
                    ) {
                        Text("Select Room Image")
                    }
                }
            },

            confirmButton = {

                Button(
                    onClick = {

                        val id =
                            selectedRoom?.id
                                ?: roomRef.push().key!!

                        if (imageUri != null) {

                            val ref = storage.reference
                                .child("rooms/$id.jpg")

                            ref.putFile(imageUri!!)
                                .continueWithTask {
                                    ref.downloadUrl
                                }
                                .addOnSuccessListener { uri ->

                                    val room = Room(
                                        id,
                                        roomName,
                                        roomPrice.toIntOrNull(),
                                        uri.toString(),
                                        true
                                    )

                                    roomRef.child(id)
                                        .setValue(room)
                                }

                        } else {

                            val room = Room(
                                id,
                                roomName,
                                roomPrice.toIntOrNull(),
                                selectedRoom?.imageUrl,
                                true
                            )

                            roomRef.child(id)
                                .setValue(room)
                        }

                        Toast.makeText(
                            context,
                            "Room Saved!",
                            Toast.LENGTH_SHORT
                        ).show()

                        showRoomDialog = false

                        selectedRoom = null
                    }
                ) {
                    Text("Save")
                }
            }
        )
    }

//////////////////////////////////////////////////////////
// ADD / EDIT MENU
//////////////////////////////////////////////////////////

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Add / Edit Menu") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") })
                    OutlinedTextField(price, { price = it }, label = { Text("Price") })
                    Button(onClick = { launcher.launch("image/*") }) {
                        Text("Select Image")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {

                    val id = selectedItem?.id ?: menuRef.push().key!!

                    if (imageUri != null) {
                        val ref = storage.reference.child("images/$id.jpg")
                        ref.putFile(imageUri!!)
                            .continueWithTask { ref.downloadUrl }
                            .addOnSuccessListener { uri ->
                                val item = MenuItem(id, name, price.toIntOrNull(), uri.toString())
                                menuRef.child(id).setValue(item)
                            }
                    } else {
                        val item = MenuItem(id, name, price.toIntOrNull(), selectedItem?.imageUrl)
                        menuRef.child(id).setValue(item)
                    }

                    showDialog = false
                    selectedItem = null

                }) {
                    Text("Save")
                }
            }
        )
    }
    Toast.makeText(
        context,
        "Menu Updated!",
        Toast.LENGTH_SHORT
    ).show()

//////////////////////////////////////////////////////////
// BOOKING
//////////////////////////////////////////////////////////

    if (showBooking) {
        AlertDialog(
            onDismissRequest = { showBooking = false },
            title = { Text("Book Order") },
            text = {
                Column {
                    OutlinedTextField(userName, { userName = it }, label = { Text("Name") })
                    OutlinedTextField(userPhone, { userPhone = it }, label = { Text("Phone") })
                }
            },
            confirmButton = {
                Button(onClick = {

                    val id = orderRef.push().key!!

                    val order = Order(
                        id,
                        selectedItem?.name,
                        userName,
                        userPhone,
                        "Pending"
                    )

                    orderRef.child(id).setValue(order)

                    Toast.makeText(context, "Order Placed!", Toast.LENGTH_SHORT).show()

                    showBooking = false

                }) {
                    Text("Confirm")
                }
            }
        )
    }

//////////////////////////////////////////////////////////
// INQUIRY DIALOG
//////////////////////////////////////////////////////////

    if (showInquiryDialog) {
        AlertDialog(
            onDismissRequest = { showInquiryDialog = false },
            title = { Text("Send Inquiry") },
            text = {
                Column {
                    OutlinedTextField(inquiryName, { inquiryName = it }, label = { Text("Name") })
                    OutlinedTextField(inquiryPhone, { inquiryPhone = it }, label = { Text("Phone") })
                    OutlinedTextField(inquiryMessage, { inquiryMessage = it }, label = { Text("Message") })
                }
            },
            confirmButton = {
                Button(onClick = {

                    val id = inquiryRef.push().key!!

                    val inquiry = Inquiry(
                        id,
                        inquiryName,
                        inquiryPhone,
                        inquiryMessage
                    )

                    inquiryRef.child(id).setValue(inquiry)

                    Toast.makeText(context, "Inquiry Sent!", Toast.LENGTH_SHORT).show()

                    showInquiryDialog = false

                }) {
                    Text("Send")
                }
            }
        )
    }

}

//////////////////////////////////////////////////////////////
// PROFILE
//////////////////////////////////////////////////////////////

@Composable
fun ProfileScreen(onBack: () -> Unit) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Button(onClick = onBack) {
            Text("Back")
        }

        Spacer(Modifier.height(10.dp))

        Text("🏡 My Home Profile", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(10.dp))

        // ROOM IMAGE
        Image(
            painter = painterResource(id = R.drawable.room),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Spacer(Modifier.height(10.dp))

        // BATHROOM IMAGE
        Image(
            painter = painterResource(id = R.drawable.bathroom),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Spacer(Modifier.height(10.dp))

        // FARM IMAGE
        Image(
            painter = painterResource(id = R.drawable.farm),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Spacer(Modifier.height(16.dp))

        Text("✔ Clean Room")
        Text("✔ Attached Bathroom")
        Text("✔ Fresh Homemade Food")
        Text("✔ Safe Stay")
    }
}
@Composable
fun GuideScreen(onBack: () -> Unit) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Button(onClick = onBack) {
            Text("Back")
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "🗺 Local Guide",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(16.dp))

        // WATERFALL

        Image(
            painter = painterResource(id = R.drawable.waterfall),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Text("🌊 Hidden Waterfall")

        Spacer(Modifier.height(20.dp))

        // VIEWPOINT

        Image(
            painter = painterResource(id = R.drawable.viewpoint),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Text("🌄 Sunset View Point")

        Spacer(Modifier.height(20.dp))

        // FARM WALK

        Image(
            painter = painterResource(id = R.drawable.farmwalk),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop
        )

        Text("🌾 Village Farm Walk")

        Spacer(Modifier.height(30.dp))
    }
}