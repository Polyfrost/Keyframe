package org.polyfrost.keyframe.playback

//? if >1.8.9 {
import net.minecraft.network.chat.LastSeenMessages
import net.minecraft.network.chat.MessageSignature
import net.minecraft.network.chat.MessageSignatureCache
import net.minecraft.network.chat.SignedMessageBody
import java.time.Instant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplayChatTest {
	@Test
	fun `signature ids still match the server when a clip starts mid session`() {
		val random = Random(1)
		val server = MessageSignatureCache.createDefault()
		val client = MessageSignatureCache.createDefault()
		val sent = mutableListOf<MessageSignature>()
		val replayed = mutableListOf<MessageSignature>()
		repeat(600) { index ->
			val seen = LastSeenMessages(sent.takeLast(60).shuffled(random).take(20))
			val body = SignedMessageBody("$index", Instant.EPOCH, 0, seen)
			val packed = body.pack(server)
			val signature = MessageSignature(random.nextBytes(MessageSignature.BYTES))
			server.push(body, signature)
			sent += signature
			if (index < 200) return@repeat
			client.push(unpackReplayedChat(packed, client), signature)
			replayed += signature
			for (known in replayed) {
				val id = server.pack(known)
				if (id != -1) assertEquals(known, client.unpack(id))
			}
		}
	}

	@Test
	fun `a missing signature seen twice in one message stays one signature`() {
		val random = Random(1)
		val server = MessageSignatureCache.createDefault()
		val client = MessageSignatureCache.createDefault()
		val (early, other, known, repeat, last) = List(5) { MessageSignature(random.nextBytes(MessageSignature.BYTES)) }
		fun send(signature: MessageSignature, vararg seen: MessageSignature, replay: Boolean = true) {
			val body = SignedMessageBody("", Instant.EPOCH, 0, LastSeenMessages(seen.toList()))
			val packed = body.pack(server)
			server.push(body, signature)
			if (replay) client.push(unpackReplayedChat(packed, client), signature)
		}
		send(early, replay = false)
		send(other, replay = false)
		send(known)
		send(repeat, early, other, early)
		send(last, early)
		assertEquals(known, client.unpack(server.pack(known)))
	}
}
//?}
