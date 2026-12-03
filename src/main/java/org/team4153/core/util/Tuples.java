package org.team4153.core.util;

public final class Tuples {
  private Tuples() {}

  public record Tuple1<T1>(
    T1 first
  ) {}

  public record Tuple2<T1, T2>(
    T1 first,
    T2 second
  ) {}

  public record Tuple3<T1, T2, T3>(
    T1 first,
    T2 second,
    T3 third
  ) {}

  public record Tuple4<T1, T2, T3, T4>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth
  ) {}

  public record Tuple5<T1, T2, T3, T4, T5>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth
  ) {}

  public record Tuple6<T1, T2, T3, T4, T5, T6>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth,
    T6 sixth
  ) {}

  public record Tuple7<T1, T2, T3, T4, T5, T6, T7>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth,
    T6 sixth,
    T7 seventh
  ) {}

  public record Tuple8<T1, T2, T3, T4, T5, T6, T7, T8>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth,
    T6 sixth,
    T7 seventh,
    T8 eighth
  ) {}

  public record Tuple9<T1, T2, T3, T4, T5, T6, T7, T8, T9>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth,
    T6 sixth,
    T7 seventh,
    T8 eighth,
    T9 ninth
  ) {}

  public record Tuple10<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10>(
    T1 first,
    T2 second,
    T3 third,
    T4 fourth,
    T5 fifth,
    T6 sixth,
    T7 seventh,
    T8 eighth,
    T9 ninth,
    T10 tenth
  ) {}
}
