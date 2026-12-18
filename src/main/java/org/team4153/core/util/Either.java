package org.team4153.core.util;

public sealed interface Either<L, R> {

  record Left<L, R>(L left) implements Either<L, R> {
    public R right() {return null;}
  }


  record Right<L, R>(R right) implements Either<L, R> {
    public L left() {return null;}
  }


  L left();
  R right();
}
