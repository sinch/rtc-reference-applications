import Foundation
import SinchRTC

// Calls are keyed by object identity, not by call id, because dial calls (Voice V2) start with an empty call id
// which is assigned by the Sinch platform later on.
final class CallRegistry {

  private var lock = NSLock()
  private var activeCalls: [ObjectIdentifier: SinchCall] = [:]
  private var uuidsByCalls: [ObjectIdentifier: UUID] = [:]
  private var uuidsByCallIds: [String: UUID] = [:]

  func reset() {
    synchronized(self.lock) {
      self.activeCalls.removeAll()
      self.uuidsByCalls.removeAll()
      self.uuidsByCallIds.removeAll()
    }
  }

  // MARK: - SinchCall API

  func addSinchCall(_ call: SinchCall) {
    synchronized(self.lock) {
      self.activeCalls[ObjectIdentifier(call)] = call
    }
  }

  func removeSinchCall(_ call: SinchCall) {
    synchronized(self.lock) {
      let key = ObjectIdentifier(call)
      self.activeCalls.removeValue(forKey: key)
      self.uuidsByCalls.removeValue(forKey: key)
      self.uuidsByCallIds.removeValue(forKey: call.callId)
    }
  }

  func sinchCall(for callId: String) -> SinchCall? {
    return synchronized(self.lock) {
      return self.activeCalls.values.first(where: { $0.callId == callId })
    }
  }

  func sinchCall(from uuid: UUID) -> SinchCall? {
    return synchronized(self.lock) {
      if let key = self.uuidsByCalls.first(where: { $0.value == uuid })?.key {
        return self.activeCalls[key]
      }

      guard let callId = self.uuidsByCallIds.first(where: { $0.value == uuid })?.key else {
        return nil
      }

      return self.activeCalls.values.first(where: { $0.callId == callId })
    }
  }

  var activeSinchCalls: [SinchCall] {
    synchronized(self.lock) {
      return Array(self.activeCalls.values)
    }
  }

  // MARK: - UUID <-> Sinch call mapping API

  // This is necessary to properly bind CallKit/LCK UUID and sinch call when making calls.
  func map(uuid: UUID, to call: SinchCall) {
    synchronized(self.lock) {
      self.uuidsByCalls[ObjectIdentifier(call)] = uuid
    }
  }

  // This is necessary to properly bind CallKit/LCK UUID and sinch call id when reporting incoming calls,
  // before the sinch call itself is available.
  func map(uuid: UUID, to callId: String) {
    synchronized(self.lock) {
      self.uuidsByCallIds[callId] = uuid
    }
  }

  func uuid(for call: SinchCall) -> UUID? {
    return synchronized(self.lock) {
      return self.uuidsByCalls[ObjectIdentifier(call)] ?? self.uuidsByCallIds[call.callId]
    }
  }

  func uuid(from callId: String) -> UUID? {
    return synchronized(self.lock) {
      return self.uuidsByCallIds[callId]
    }
  }
}
