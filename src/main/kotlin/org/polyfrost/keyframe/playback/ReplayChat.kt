package org.polyfrost.keyframe.playback

//? if >1.8.9 {
import net.minecraft.network.chat.LastSeenMessages
import net.minecraft.network.chat.MessageSignature
import net.minecraft.network.chat.MessageSignatureCache
import net.minecraft.network.chat.SignedMessageBody
import kotlin.random.Random

fun unpackReplayedChat(body: SignedMessageBody.Packed, cache: MessageSignatureCache): SignedMessageBody {
	val missing = HashMap<Int, MessageSignature>()
	val seen = body.lastSeen().entries().map { entry ->
		entry.unpack(cache).orElseGet {
			missing.getOrPut(entry.id()) { MessageSignature(Random.nextBytes(MessageSignature.BYTES)) }
		}
	}
	return SignedMessageBody(body.content(), body.timeStamp(), body.salt(), LastSeenMessages(seen))
}
//?}
